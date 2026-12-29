package org.example.service;

import org.example.DTO.LocationDriftRequest;
import org.example.repository.LocationDriftRepository;
import org.example.repository.LocationDriftRepository.Material;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class LocationDriftService {
    private static final String PRESENT = "PRESENT";
    private static final String MISSING = "MISSING";
    private static final String EXTRA = "EXTRA";
    private static final String EMPTY = "EMPTY";

    private final LocationDriftRepository repository;
    private final PermissionService permissionService;

    public LocationDriftService(LocationDriftRepository repository, PermissionService permissionService) {
        this.repository = repository;
        this.permissionService = permissionService;
    }

    public Map<String, Object> load(LocationDriftRequest request) {
        String storageCode = requireStorage(request.storageCode, false);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("storageCode", storageCode);
        result.put("batchId", UUID.randomUUID().toString());
        result.put("items", repository.inventory(storageCode));
        result.putAll(repository.previousChecks(storageCode));
        return result;
    }

    public Material lookup(LocationDriftRequest request) {
        return requireMaterial(request.flCode);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> submit(LocationDriftRequest request, String account) {
        String batchId = requireBatchId(request.batchId);
        String storageCode = requireStorage(request.storageCode, true);
        if (request.items == null) throw new IllegalArgumentException("缺少核验明细");

        // 同一请求重试时返回已保存的结果，新一轮核验使用不同批次。
        List<Map<String, Object>> saved = repository.batch(batchId);
        if (!saved.isEmpty()) {
            verifyRetry(saved, storageCode, account, request.items);
            return submitted(batchId, true);
        }

        Map<String, Material> expected = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Material item : repository.inventory(storageCode)) {
            expected.put(item.flCode, item);
        }
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        List<Material> results = new ArrayList<>();
        for (LocationDriftRequest.Item decision : request.items) {
            if (decision == null) throw new IllegalArgumentException("核验明细不能为空");
            String code = requiredCode(decision.flCode, "辅料编码");
            if (!seen.add(code)) throw new IllegalArgumentException("辅料编码重复：" + code);

            Material item = expected.remove(code);
            if (item != null) {
                if (!PRESENT.equals(decision.status) && !MISSING.equals(decision.status)) {
                    throw new IllegalArgumentException("库存清单已变化或辅料未确认，请重新扫描库位：" + code);
                }
            } else {
                if (!EXTRA.equals(decision.status)) {
                    throw new IllegalArgumentException("库存清单已变化，请重新扫描库位：" + code);
                }
                item = requireMaterial(code);
                // 辅料档案匹配采用数据库原始编码，防止别名/大小写导致重复记录。
                if (!item.flCode.equalsIgnoreCase(code) && !seen.add(item.flCode)) {
                    throw new IllegalArgumentException("辅料编码重复：" + item.flCode);
                }
                if (expected.containsKey(item.flCode)) {
                    throw new IllegalArgumentException("该辅料已在系统库存清单，请重新扫描库位：" + item.flCode);
                }
            }
            item.status = decision.status;
            results.add(item);
        }
        if (!expected.isEmpty()) {
            throw new IllegalArgumentException("仍有系统辅料未核验或库存清单已变化，请重新确认全部明细");
        }
        if (results.isEmpty()) {
            Material empty = new Material();
            empty.flCode = "";
            empty.flAllName = "";
            empty.flUnit = "";
            empty.expectedNumber = BigDecimal.ZERO;
            empty.status = EMPTY;
            results.add(empty);
        }

        String operator = permissionService.findDisplayNameByUsername(account);
        repository.save(batchId, storageCode, account, operator, results);
        return submitted(batchId, false);
    }

    public Map<String, Object> list(LocationDriftRequest request) {
        LocalDate[] dates = validateFilters(request);
        return repository.list(request, dates[0], dates[1]);
    }

    public List<Map<String, Object>> exportRecords(LocationDriftRequest request) {
        LocalDate[] dates = validateFilters(request);
        return repository.exportRecords(request, dates[0], dates[1]);
    }

    private LocalDate[] validateFilters(LocationDriftRequest request) {
        if (request.status != null && !request.status.isEmpty() &&
                !Arrays.asList(PRESENT, MISSING, EXTRA, EMPTY).contains(request.status)) {
            throw new IllegalArgumentException("核验状态无效");
        }
        LocalDate start = parseDate(request.startDate);
        LocalDate end = parseDate(request.endDate);
        if (start != null && end != null && start.isAfter(end)) {
            throw new IllegalArgumentException("开始日期不能晚于结束日期");
        }
        return new LocalDate[]{start, end};
    }

    private String requireStorage(String value, boolean lock) {
        String code = requiredCode(value, "库位编码");
        String storage = repository.findStorage(code, lock);
        if (storage == null) throw new IllegalArgumentException("库位不存在或已停用，请核对后重新扫描");
        return storage;
    }

    private Material requireMaterial(String value) {
        String code = requiredCode(value, "辅料编码");
        Material material = repository.material(code);
        if (material == null) throw new IllegalArgumentException("辅料编码不存在或已停用：" + code);
        return material;
    }

    private String requiredCode(String value, String field) {
        String code = value == null ? "" : value.trim();
        if (code.isEmpty() || code.length() > 255) throw new IllegalArgumentException(field + "无效");
        return code;
    }

    private String requireBatchId(String value) {
        try {
            if (value != null && UUID.fromString(value).toString().equals(value)) return value;
        } catch (IllegalArgumentException ignored) {
            // 非 UUID 值统一提示重新扫描库位。
        }
        throw new IllegalArgumentException("核验批次无效，请重新扫描库位");
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() >= 1000 && date.getYear() <= 9998) return date;
        } catch (DateTimeParseException ignored) {
            // 统一返回日期校验提示。
        }
        throw new IllegalArgumentException("请输入有效的核验日期");
    }

    private void verifyRetry(List<Map<String, Object>> saved, String storageCode, String account,
                             List<LocationDriftRequest.Item> requested) {
        Map<String, String> stored = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Map<String, Object> row : saved) {
            if (!storageCode.equals(row.get("storage_code")) || !account.equals(row.get("operator_account"))) {
                throw new IllegalArgumentException("该核验批次已被使用，请重新扫描库位");
            }
            if (!EMPTY.equals(row.get("check_status"))) {
                stored.put((String) row.get("fl_code"), (String) row.get("check_status"));
            }
        }
        if (stored.size() != requested.size()) throw new IllegalArgumentException("该批次已保存，请重新扫描库位");
        for (LocationDriftRequest.Item item : requested) {
            if (item == null || item.flCode == null || item.status == null || !item.status.equals(stored.remove(item.flCode))) {
                throw new IllegalArgumentException("该批次已保存，请重新扫描库位");
            }
        }
    }

    private Map<String, Object> submitted(String batchId, boolean alreadySaved) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batchId);
        result.put("alreadySaved", alreadySaved);
        return result;
    }
}
