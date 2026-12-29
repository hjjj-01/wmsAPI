package org.example.service;

import org.example.model.PudaBagBarcodeRequest;
import org.example.model.PudaBagDeleteRequest;
import org.example.model.PudaBagName;
import org.example.model.PudaBagRecord;
import org.example.model.PudaBagScan;
import org.example.model.PudaBackGoods;
import org.example.model.PudaCompany;
import org.example.model.PudaPdaRecord;
import org.example.repository.PudaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class PudaService {
    private final PudaRepository repository;
    private final StringRedisTemplate redisTemplate;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // 兼容旧页面的删除密码，部署时可通过配置替换其 BCrypt 校验值。
    @Value("${puda.bag-delete-password-hash:$2a$10$QE3rxI9sO4/H6aTLyaHz2OKBHD02dveU09nE.gpzduAz/HOgoye6W}")
    private String bagDeletePasswordHash;

    public PudaService(PudaRepository repository, StringRedisTemplate redisTemplate) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
    }

    public List<PudaCompany> checkCompany() {
        return repository.checkCompany();
    }

    @Transactional
    public boolean commitBackOrders(List<PudaBackGoods> records) {
        if (records == null || records.isEmpty() || records.stream().anyMatch(Objects::isNull)) {
            return false;
        }
        repository.commitBackGoods(records);
        return true;
    }

    public List<PudaBackGoods> getBackOrdersList() {
        return repository.getBackOrdersList();
    }

    public List<PudaBackGoods> getBackOrderDetail(String backOrders) {
        return repository.getBackOrderDetail(backOrders);
    }

    public boolean verifyBackOrder(String backOrders) {
        return repository.verifyBackOrder(backOrders) > 0;
    }

    @Transactional
    public void pdaCommit(PudaPdaRecord record) {
        requireText(record.getPdaNo(), "请填写PDA编号");
        requireText(record.getOperator(), "请填写登记人员");
        requireText(record.getDateTime(), "请填写登记时间");
        requireText(record.getSark(), "后端接收不到充电站信息");

        if (!"已取走".equals(record.getAction()) && !"空闲中".equals(record.getAction())) {
            throw new IllegalArgumentException("操作错误");
        }
        PudaPdaRecord existing = requireStationPda(record);
        if ("已取走".equals(record.getAction()) && "已取走".equals(existing.getAction())) {
            throw new IllegalArgumentException("此PDA已被取走！");
        }

        int affectedRows;
        if ("已取走".equals(record.getAction())) {
            affectedRows = repository.borrowPda(record, existing.getId());
        } else {
            affectedRows = repository.returnPda(record, existing);
        }
        if (affectedRows != 1) {
            throw new IllegalArgumentException("PDA状态已变化，请重新登记");
        }
        if (repository.insertPdaOperation(existing, record) != 1) {
            throw new DataIntegrityViolationException("PDA登记流水保存失败");
        }
    }

    public String requireStationPdaNo(PudaPdaRecord record) {
        requireText(record.getPdaNo(), "请填写PDA编号");
        requireText(record.getSark(), "后端接收不到充电站信息");
        return requireStationPda(record).getPdaNo();
    }

    private PudaPdaRecord requireStationPda(PudaPdaRecord record) {
        String pdaNo;
        try {
            pdaNo = String.valueOf(Integer.parseInt(record.getPdaNo().trim()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("PDA编号不存在!");
        }
        List<PudaPdaRecord> records = repository.findPda(pdaNo);
        if (records.isEmpty()) {
            throw new IllegalArgumentException("PDA编号不存在!");
        }
        if (records.size() != 1) {
            throw new IllegalArgumentException("PDA编号存在重复记录，请联系管理员");
        }
        PudaPdaRecord existing = records.get(0);
        if (!Objects.equals(existing.getSark(), record.getSark())) {
            throw new IllegalArgumentException(existing.getSark() == null
                    ? "该PDA未设置所属充电站" : existing.getSark());
        }

        return existing;
    }

    public List<PudaPdaRecord> pdaCheck(PudaPdaRecord record) {
        return repository.pdaCheck(record);
    }

    public void bagCommit(PudaBagRecord record) {
        requireText(record.getOperator(), "请填写登记人");
        requireText(record.getDateTime(), "请选择日期");
        if (repository.bagCommit(record) != 1) {
            throw new IllegalArgumentException("登记失败");
        }
    }

    public List<PudaBagRecord> bagCheck(PudaBagRecord record) {
        validateDateRange(record);
        return repository.bagCheck(record);
    }

    public List<PudaBagRecord> newBagCheck(PudaBagRecord record) {
        validateDateRange(record);
        return repository.newBagCheck(record);
    }

    public void bagDelete(PudaBagDeleteRequest request) {
        if (!"普达仓".equals(request.getStock()) || request.getPdBagId() == null || request.getPdBagId() <= 0) {
            throw new IllegalArgumentException("仅支持作废普达仓旧模式记录");
        }
        if (request.getPassword() == null || !passwordEncoder.matches(request.getPassword(), bagDeletePasswordHash)) {
            throw new IllegalArgumentException("密码错误，删除失败");
        }
        if (repository.bagDelete(request.getPdBagId()) != 1) {
            throw new IllegalArgumentException("记录不存在或已作废");
        }
    }

    public List<PudaBagName> bagGetName(PudaBagName request) {
        return repository.bagGetName(request.getWarehouse());
    }

    @Transactional
    public long generateBarcode(PudaBagBarcodeRequest request) {
        String person = request.getPerson();
        requireText(person, "请选择人员");
        requireText(request.getSpec(), "请选择袋子规格");
        requireText(request.getWarehouse(), "请选择仓库");
        Long requestedCount = request.getPrintNums();
        if (requestedCount == null || requestedCount <= 0 || requestedCount > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("打印数量须为有效的正整数");
        }
        int printNums = requestedCount.intValue();

        Long lastStoredSequence = null;
        if (!repository.hasBagBarcodePerson(person)) {
            lastStoredSequence = repository.findLastBagBarcodeSequence(person);
            if (lastStoredSequence == null) {
                throw new IllegalArgumentException("人员编码不存在");
            }
        }

        // 与旧接口共用人员编码对应的 Redis 键，保证两边并行运行时也使用同一序列。
        ValueOperations<String, String> counters = redisTemplate.opsForValue();
        if (counters.get(person) == null) {
            if (lastStoredSequence == null) {
                lastStoredSequence = repository.findLastBagBarcodeSequence(person);
            }
            long seed = lastStoredSequence == null ? 0L : lastStoredSequence;
            counters.setIfAbsent(person, Long.toString(seed));
        }
        Long lastSequence = counters.increment(person, printNums);
        if (lastSequence == null || lastSequence < printNums) {
            throw new DataIntegrityViolationException("Invalid bag barcode sequence");
        }
        repository.insertBagBarcodes(request, lastSequence - printNums + 1, printNums);
        return lastSequence;
    }

    public void updateBagCode(PudaBagScan scan) {
        requireText(scan.getBarcode(), "请输入条码");
        requireText(scan.getDateTime(), "请填写登记日期");
        scan.setBarcode(scan.getBarcode().trim());
        List<PudaBagScan> records = repository.findBagCode(scan.getBarcode());
        if (records.isEmpty()) {
            throw new IllegalArgumentException("该箱码不存在");
        }
        if (records.size() != 1) {
            throw new IllegalArgumentException("该箱码存在重复记录，请联系管理员");
        }
        PudaBagScan existing = records.get(0);
        if (!Integer.valueOf(0).equals(existing.getComplete())
                || repository.updateBagCode(scan, existing.getId()) != 1) {
            throw new IllegalArgumentException("该箱码已登记");
        }
    }

    private void validateDateRange(PudaBagRecord record) {
        boolean hasStart = record.getDateTime() != null && !record.getDateTime().trim().isEmpty();
        boolean hasEnd = record.getBackTime() != null && !record.getBackTime().trim().isEmpty();
        if (hasStart != hasEnd) {
            throw new IllegalArgumentException("请选择完整的时间范围");
        }
    }

    private void requireText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
    }
}
