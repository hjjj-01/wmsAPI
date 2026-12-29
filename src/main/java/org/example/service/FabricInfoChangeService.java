package org.example.service;

import org.example.DTO.FabricInfoChangeRequest;
import org.example.DTO.FabricInfoChangeRequest.BatchEdit;
import org.example.DTO.FabricInfoChangeRequest.Details;
import org.example.DTO.FabricInfoChangeRequest.SelectedFabric;
import org.example.repository.FabricInfoChangeRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class FabricInfoChangeService {
    private static final String PENDING = "PENDING";
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";
    private final FabricInfoChangeRepository repository;
    private final PermissionService permissions;

    public FabricInfoChangeService(FabricInfoChangeRepository repository, PermissionService permissions) {
        this.repository = repository;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> material(String value) {
        Map<String, Object> current = repository.activeMaterial(code(value), false);
        current.put("pending", repository.hasPending(current.get("fabric_id")));
        return current;
    }

    @Transactional
    public void submit(FabricInfoChangeRequest request, String account) {
        Map<String, Object> current = repository.activeMaterial(code(request.fabricCode), false);
        Details proposed = validatedChange(current, request);
        try {
            repository.create(current, proposed, account, permissions.findDisplayNameByUsername(account));
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("该面料已有待审批申请，请审核后再提交");
        }
    }

    @Transactional
    public Map<String, Object> edit(FabricInfoChangeRequest request) {
        Map<String, Object> current = repository.activeMaterial(code(request.fabricCode), true);
        Details proposed = validatedChange(current, request);
        saveMaterial(current, proposed);
        return current;
    }

    @Transactional
    public List<Map<String, Object>> batchEdit(BatchEdit request) {
        if (request.materials == null || request.materials.size() < 2) {
            throw new IllegalArgumentException("请至少勾选两条面料记录");
        }
        Details proposed = request.proposed;
        if (proposed == null ||
                (proposed.fabricName == null && proposed.fabricColor == null && proposed.fabricWidth == null)) {
            throw new IllegalArgumentException("请至少选择一个修改字段");
        }
        if (proposed.fabricName != null && text(proposed.fabricName, "面料名称").isEmpty()) {
            throw new IllegalArgumentException("请输入面料名称");
        }

        Map<Integer, Details> originals = new LinkedHashMap<>();
        for (SelectedFabric selection : request.materials) {
            if (selection == null || selection.fabricId == null || selection.fabricId <= 0 ||
                    selection.original == null || originals.putIfAbsent(selection.fabricId, selection.original) != null) {
                throw new IllegalArgumentException("所选面料记录无效，请重新勾选");
            }
        }
        List<Map<String, Object>> materials = repository.lockActiveMaterials(new ArrayList<>(originals.keySet()));
        if (materials.size() != originals.size()) {
            throw new IllegalArgumentException("部分面料已停用或不存在，请重新查询后勾选");
        }
        Map<String, Object> first = materials.get(0);
        List<Details> changes = new ArrayList<>();
        for (Map<String, Object> material : materials) {
            if (!Objects.equals(first.get("fabric_name"), material.get("fabric_name")) ||
                    !Objects.equals(first.get("fabric_width"), material.get("fabric_width"))) {
                throw new IllegalArgumentException("批量修改要求所选面料的名称和幅宽一致");
            }
            Details original = originals.get(material.get("fabric_id"));
            if (!matches(material, original)) {
                throw new IllegalArgumentException("所选面料档案已变更，请重新查询后勾选");
            }
            Details change = new Details();
            change.fabricName = proposed.fabricName == null ? original.fabricName :
                    optionalText(proposed.fabricName, original.fabricName, "面料名称");
            change.fabricColor = proposed.fabricColor == null ? original.fabricColor :
                    optionalText(proposed.fabricColor, original.fabricColor, "面料颜色");
            change.fabricWidth = proposed.fabricWidth == null ? original.fabricWidth :
                    optionalText(proposed.fabricWidth, original.fabricWidth, "幅宽");
            changes.add(change);
        }
        List<Map<String, Object>> updated = new ArrayList<>();
        for (int i = 0; i < materials.size(); i++) {
            Map<String, Object> material = materials.get(i);
            Details change = changes.get(i);
            if (!matches(material, change)) {
                saveMaterial(material, change);
                updated.add(material);
            }
        }
        if (updated.isEmpty()) throw new IllegalArgumentException("请至少修改一项资料");
        return updated;
    }

    private void saveMaterial(Map<String, Object> current, Details proposed) {
        repository.updateMaterial(current, proposed);
        current.put("fabric_name", proposed.fabricName);
        current.put("fabric_color", proposed.fabricColor);
        current.put("fabric_width", proposed.fabricWidth);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(FabricInfoChangeRequest request) {
        String code = text(request.fabricCode, "面料编码");
        String status = request.status == null ? "" : request.status;
        if (!status.isEmpty() && !Arrays.asList(PENDING, APPROVED, REJECTED).contains(status)) {
            throw new IllegalArgumentException("审批状态无效");
        }
        int page = Math.max(1, request.pageNum == null ? 1 : request.pageNum);
        int size = Math.max(1, Math.min(100, request.pageSize == null ? 20 : request.pageSize));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", repository.count(code, status));
        result.put("rows", repository.list(code, status, page, size));
        return result;
    }

    public long pendingCount() {
        return repository.count("", PENDING);
    }

    @Transactional
    public void review(FabricInfoChangeRequest request, String account) {
        if (request.id == null || request.id <= 0) throw new IllegalArgumentException("申请编号无效");
        if (!APPROVED.equals(request.status) && !REJECTED.equals(request.status)) {
            throw new IllegalArgumentException("请选择通过或驳回");
        }
        Map<String, Object> change = repository.lockRequest(request.id);
        if (request.status.equals(change.get("status"))) return;
        if (!PENDING.equals(change.get("status"))) throw new IllegalArgumentException("该申请已处理，请刷新列表");
        if (APPROVED.equals(request.status)) {
            Map<String, Object> current = repository.activeMaterial((String) change.get("fabric_code"), true);
            if (!Objects.equals(change.get("fabric_id"), current.get("fabric_id")) ||
                    !matches(current, details(change, "old_"))) {
                throw new IllegalArgumentException("面料档案已变更，请驳回后重新提交申请");
            }
            repository.updateMaterial(current, details(change, "new_"));
        }
        repository.review(request.id, request.status, account, permissions.findDisplayNameByUsername(account));
    }

    private Details validatedChange(Map<String, Object> current, FabricInfoChangeRequest request) {
        if (request.original == null || request.proposed == null ||
                !Objects.equals(request.fabricId, current.get("fabric_id")) || !matches(current, request.original)) {
            throw new IllegalArgumentException("面料档案已变更，请重新加载后修改");
        }
        Details proposed = new Details();
        proposed.fabricName = text(request.proposed.fabricName, "面料名称");
        if (proposed.fabricName.isEmpty()) throw new IllegalArgumentException("请输入面料名称");
        if (proposed.fabricName.equals(text(request.original.fabricName, "面料名称"))) {
            proposed.fabricName = request.original.fabricName;
        }
        proposed.fabricColor = optionalText(request.proposed.fabricColor, request.original.fabricColor, "面料颜色");
        proposed.fabricWidth = optionalText(request.proposed.fabricWidth, request.original.fabricWidth, "幅宽");
        if (matches(current, proposed)) throw new IllegalArgumentException("请至少修改一项资料");
        return proposed;
    }

    private boolean matches(Map<String, Object> material, Details details) {
        return Objects.equals(material.get("fabric_name"), details.fabricName) &&
                Objects.equals(material.get("fabric_color"), details.fabricColor) &&
                Objects.equals(material.get("fabric_width"), details.fabricWidth);
    }

    private Details details(Map<String, Object> change, String prefix) {
        Details details = new Details();
        details.fabricName = (String) change.get(prefix + "name");
        details.fabricColor = (String) change.get(prefix + "color");
        details.fabricWidth = (String) change.get(prefix + "width");
        return details;
    }

    private String code(String value) {
        String code = text(value, "面料编码");
        if (code.isEmpty()) throw new IllegalArgumentException("请输入面料编码");
        return code;
    }

    private String optionalText(String value, String current, String label) {
        String normalized = text(value, label);
        if (normalized.equals(text(current, label))) return current;
        return normalized.isEmpty() ? null : normalized;
    }

    private String text(String value, String label) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 255) {
            throw new IllegalArgumentException(label + "最多255个字符");
        }
        return normalized;
    }
}
