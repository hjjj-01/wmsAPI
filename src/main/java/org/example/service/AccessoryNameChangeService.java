package org.example.service;

import org.example.DTO.AccessoryNameChangeRequest;
import org.example.DTO.AccessoryNameChangeRequest.Names;
import org.example.repository.AccessoryNameChangeRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
public class AccessoryNameChangeService {
    private static final String PENDING = "PENDING";
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";

    private final AccessoryNameChangeRepository repository;
    private final PermissionService permissions;

    public AccessoryNameChangeService(AccessoryNameChangeRepository repository, PermissionService permissions) {
        this.repository = repository;
        this.permissions = permissions;
    }

    public Map<String, Object> material(String code) {
        Map<String, Object> material = repository.activeMaterial(requireCode(code), false);
        material.put("pending", repository.hasPending(material.get("fl_id")));
        return material;
    }

    @Transactional
    public void submit(AccessoryNameChangeRequest request, String account) {
        if (request.original == null || request.proposed == null) throw new IllegalArgumentException("缺少修改前后资料");
        Map<String, Object> material = repository.activeMaterial(requireCode(request.flCode), false);
        if (!sameNames(material, request.original)) throw new IllegalArgumentException("辅料档案已变更，请重新打开修改窗口");
        Names proposed = new Names();
        proposed.flName = text(request.proposed.flName, "辅料名称");
        proposed.flColor = optionalText(request.proposed.flColor, material.get("fl_color"), "辅料颜色");
        proposed.flType = optionalText(request.proposed.flType, material.get("fl_type"), "辅料规格");
        if (proposed.flName.isEmpty()) throw new IllegalArgumentException("请输入辅料名称");
        if (sameNames(material, proposed)) throw new IllegalArgumentException("请至少修改一项资料");
        String fullName = text(proposed.flName + Objects.toString(proposed.flColor, "") +
                Objects.toString(proposed.flType, ""), "辅料全称");
        try {
            repository.create(material, proposed, fullName, account, permissions.findDisplayNameByUsername(account));
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("该辅料已有待审批申请，请审核后再提交");
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(AccessoryNameChangeRequest request) {
        String code = text(request.flCode, "辅料编码");
        String status = request.status == null ? "" : request.status;
        if (!status.isEmpty() && !Arrays.asList(PENDING, APPROVED, REJECTED).contains(status))
            throw new IllegalArgumentException("审批状态无效");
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
    public void review(AccessoryNameChangeRequest request, String account) {
        if (request.id == null || request.id <= 0) throw new IllegalArgumentException("申请编号无效");
        if (!APPROVED.equals(request.status) && !REJECTED.equals(request.status))
            throw new IllegalArgumentException("请选择通过或驳回");
        Map<String, Object> change = repository.lockRequest(request.id);
        if (request.status.equals(change.get("status"))) return;
        if (!PENDING.equals(change.get("status"))) throw new IllegalArgumentException("该申请已处理，请刷新列表");
        if (APPROVED.equals(request.status)) {
            Map<String, Object> material = repository.activeMaterial((String) change.get("fl_code"), true);
            if (!Objects.equals(material.get("fl_id"), change.get("fl_id")) ||
                    !Objects.equals(material.get("fl_name"), change.get("old_name")) ||
                    !Objects.equals(material.get("fl_color"), change.get("old_color")) ||
                    !Objects.equals(material.get("fl_type"), change.get("old_spec")) ||
                    !Objects.equals(material.get("fl_all_name"), change.get("old_full_name"))) {
                throw new IllegalArgumentException("辅料档案已变更，请驳回后重新提交申请");
            }
            repository.updateMaterial(change);
        }
        repository.review(request.id, request.status, account, permissions.findDisplayNameByUsername(account));
    }

    private boolean sameNames(Map<String, Object> material, Names names) {
        return Objects.equals(material.get("fl_name"), names.flName) &&
                Objects.equals(material.get("fl_color"), names.flColor) &&
                Objects.equals(material.get("fl_type"), names.flType);
    }

    private String requireCode(String value) {
        String code = text(value, "辅料编码");
        if (code.isEmpty()) throw new IllegalArgumentException("请输入辅料编码");
        return code;
    }

    private String optionalText(String value, Object current, String label) {
        String normalized = text(value, label);
        return normalized.isEmpty() && current == null ? null : normalized;
    }

    private String text(String value, String label) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 255)
            throw new IllegalArgumentException(label + "最多255个字符");
        return normalized;
    }
}
