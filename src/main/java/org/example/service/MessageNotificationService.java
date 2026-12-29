package org.example.service;

import org.example.repository.MessageEmployeeRepository;
import org.example.repository.MessageNotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 消息提醒业务：独立消息员工注册、部门、消息下发、连接及员工确认。
 */
@Service
public class MessageNotificationService {

    @Autowired
    private MessageNotificationRepository messageNotificationRepository;

    @Autowired
    private MessageEmployeeRepository messageEmployeeRepository;

    @Transactional
    public Map<String, Object> send(String title,
                                    String content,
                                    String level,
                                    Integer createdBy,
                                    String createdByName,
                                    List<Integer> targetEmployeeIds) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("消息标题不能为空");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("消息内容不能为空");
        }

        String normalizedLevel = level == null || level.trim().isEmpty()
                ? "info" : level.trim().toLowerCase();
        if (!"info".equals(normalizedLevel)
                && !"warning".equals(normalizedLevel)
                && !"error".equals(normalizedLevel)
                && !"success".equals(normalizedLevel)) {
            throw new IllegalArgumentException("消息级别仅支持 info、warning、error、success");
        }

        Map<String, Object> result = messageNotificationRepository.createNotification(
                title.trim(), content, normalizedLevel, createdBy, createdByName, targetEmployeeIds);
        if (targetEmployeeIds != null && !targetEmployeeIds.isEmpty()
                && ((Number) result.get("recipientCount")).intValue() == 0) {
            throw new IllegalArgumentException("没有有效的启用消息员工，消息未下发");
        }
        return result;
    }

    public Map<String, Object> list(String keyword, Integer status, Integer pageNum, Integer pageSize) {
        return messageNotificationRepository.listNotifications(
                keyword, status, pageNum == null ? 1 : pageNum, pageSize == null ? 20 : pageSize);
    }

    public Map<String, Object> detail(Long notificationId) {
        return messageNotificationRepository.findNotification(notificationId);
    }

    public List<Map<String, Object>> receipts(Long notificationId) {
        return notificationId == null
                ? Collections.emptyList()
                : messageNotificationRepository.findRecipients(notificationId);
    }

    public List<Map<String, Object>> departments(boolean enabledOnly) {
        return messageEmployeeRepository.listDepartments(enabledOnly);
    }

    @Transactional
    public Map<String, Object> addDepartment(String name, Integer sortOrder, Integer status) {
        String normalized = normalizeName(name, "部门名称");
        if (normalized.length() > 100) {
            throw new IllegalArgumentException("部门名称不能超过 100 个字符");
        }
        if (messageEmployeeRepository.findDepartmentByName(normalized) != null) {
            throw new IllegalArgumentException("部门名称已存在");
        }
        return messageEmployeeRepository.addDepartment(normalized, sortOrder, status);
    }

    @Transactional
    public Map<String, Object> updateDepartment(Long id, String name, Integer sortOrder, Integer status) {
        if (id == null || messageEmployeeRepository.findDepartment(id) == null) {
            throw new IllegalArgumentException("部门不存在");
        }
        if (name != null) {
            String normalized = normalizeName(name, "部门名称");
            if (normalized.length() > 100) {
                throw new IllegalArgumentException("部门名称不能超过 100 个字符");
            }
            Map<String, Object> duplicate = messageEmployeeRepository.findDepartmentByName(normalized);
            if (duplicate != null && !id.equals(((Number) duplicate.get("id")).longValue())) {
                throw new IllegalArgumentException("部门名称已存在");
            }
            name = normalized;
        }
        int updated = messageEmployeeRepository.updateDepartment(id, name, sortOrder, status);
        return updated > 0 ? messageEmployeeRepository.findDepartment(id) : null;
    }

    @Transactional
    public boolean deleteDepartment(Long id) {
        return id != null && messageEmployeeRepository.deleteDepartment(id) > 0;
    }

    public List<Map<String, Object>> employees(Integer status, Long departmentId) {
        return messageEmployeeRepository.listEmployees(status, departmentId);
    }

    /**
     * 员工端连接服务器即完成注册。clientId 是安装实例唯一标识，重复注册会更新员工资料。
     */
    @Transactional
    public Map<String, Object> registerEmployee(String name,
                                                Long departmentId,
                                                String serverAddress,
                                                String clientId,
                                                String deviceName,
                                                String clientVersion,
                                                String ip) {
        String normalizedName = normalizeName(name, "员工名称");
        if (normalizedName.length() > 100) {
            throw new IllegalArgumentException("员工名称不能超过 100 个字符");
        }
        validateClientId(clientId);
        String normalizedServerAddress = serverAddress == null ? "" : serverAddress.trim();
        if (normalizedServerAddress.length() > 500) {
            throw new IllegalArgumentException("服务器地址不能超过 500 个字符");
        }

        Map<String, Object> result = messageEmployeeRepository.register(
                normalizedName,
                departmentId,
                normalizedServerAddress,
                clientId.trim(),
                trimToNull(deviceName),
                trimToNull(clientVersion),
                ip);
        int employeeId = ((Number) result.get("employeeId")).intValue();
        messageNotificationRepository.upsertSession(
                employeeId, normalizedName, clientId.trim(), deviceName, clientVersion, ip);
        result.put("connected", true);
        result.put("pending", pending(employeeId));
        result.put("registrationToken", result.get("token"));
        java.util.Map<String, Object> profile = new java.util.HashMap<>(result);
        profile.remove("token");
        profile.remove("registrationToken");
        profile.remove("pending");
        result.put("employee", profile);
return result;
    }

    /** 根据员工端 opaque Bearer token 查询当前消息员工。 */
    public Map<String, Object> employeeByToken(String token) {
        return messageEmployeeRepository.findByToken(token);
    }

    /**
     * 兼容已登录旧员工端，但新员工端应使用 registerEmployee 返回的 token。
     */
    public Map<String, Object> initialize(Integer employeeId,
                                          String employeeName,
                                          String clientId,
                                          String deviceName,
                                          String clientVersion,
                                          String ip) {
        validateClientId(clientId);
        if (employeeId == null || !messageEmployeeRepository.isActiveEmployee(employeeId.longValue())) {
            throw new IllegalArgumentException("消息员工不存在或已停用");
        }
        messageEmployeeRepository.touchEmployee(employeeId.longValue(), clientId.trim(), deviceName, clientVersion, ip);
        messageNotificationRepository.upsertSession(
                employeeId, employeeName, clientId.trim(), deviceName, clientVersion, ip);

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("employeeId", employeeId);
        result.put("userId", employeeId);
        result.put("employeeName", employeeName);
        result.put("userName", employeeName);
        result.put("clientId", clientId.trim());
        result.put("connected", true);
        result.put("pending", pending(employeeId));
return result;
    }

    public Map<String, Object> heartbeat(Integer employeeId, String clientId, String ip) {
        validateClientId(clientId);
        int updated = messageNotificationRepository.heartbeat(employeeId, clientId.trim(), ip);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("clientId", clientId.trim());
        result.put("connected", updated > 0);
        result.put("pending", pending(employeeId));
return result;
    }

    public List<Map<String, Object>> pending(Integer employeeId) {
        return messageNotificationRepository.findPendingForUser(employeeId);
    }

    public List<Map<String, Object>> history(Integer employeeId, Integer limit) {
        int safeLimit = limit == null ? 5 : limit;
        return messageNotificationRepository.findHistoryForUser(employeeId, safeLimit);
    }
    public boolean acknowledge(Long notificationId,
                               Integer employeeId,
                               String clientId,
                               String ip) {
        if (notificationId == null) {
            throw new IllegalArgumentException("notificationId 不能为空");
        }
        validateClientId(clientId);
        String normalizedClientId = clientId.trim();
        if (!messageNotificationRepository.hasSession(employeeId, normalizedClientId)) {
            return false;
        }
        if (!messageNotificationRepository.hasRecipient(notificationId, employeeId)) {
            return false;
        }
        if (messageNotificationRepository.isAcknowledged(notificationId, employeeId)) {
            return true;
        }
        int updated = messageNotificationRepository.acknowledge(
                notificationId, employeeId, normalizedClientId, ip);
        return updated > 0 || messageNotificationRepository.isAcknowledged(notificationId, employeeId);
    }

    public List<Map<String, Object>> sessions(Integer employeeId, Boolean onlineOnly) {
        return messageNotificationRepository.listSessions(employeeId, onlineOnly);
    }

    @Transactional
    public boolean withdraw(Long notificationId) {
        return notificationId != null
                && messageNotificationRepository.withdraw(notificationId) > 0;
    }

    private String normalizeName(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + "不能为空");
        }
        return value.trim();
    }

    private String trimToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private void validateClientId(String clientId) {
        if (clientId == null || clientId.trim().isEmpty()) {
            throw new IllegalArgumentException("clientId 不能为空，员工端初始化时请提供安装实例 ID");
        }
        if (clientId.trim().length() > 128) {
            throw new IllegalArgumentException("clientId 长度不能超过 128");
        }
    }
}






