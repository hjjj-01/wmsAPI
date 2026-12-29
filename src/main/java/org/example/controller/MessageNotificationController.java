package org.example.controller;

import org.example.service.MessageNotificationService;
import org.example.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息提醒接口。
 *
 * <p>消息员工名单独立于系统 user_table。员工端首次注册返回 opaque token，
 * 后续 session/pending/ack 请求使用 Authorization: Bearer &lt;token&gt;。</p>
 */
@RestController
@RequestMapping("/api")
public class MessageNotificationController {

    @Autowired
    private MessageNotificationService messageNotificationService;

    @Autowired
    private PermissionService permissionService;

    // ==================== 后台消息管理 ====================

    @PostMapping({"/messages", "/messages/notifications", "/messages/admin/send", "/message/admin/send", "/message/send"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> send(@RequestBody Map<String, Object> body,
                                  Authentication authentication) {
        Integer creatorId = resolveUserId(authentication);
        if (creatorId == null) {
            return unauthorized();
        }

        try {
            String title = text(body.get("title"));
            String content = text(body.get("content"));
            if (content == null) {
                content = text(body.get("message"));
            }
            String level = text(body.get("level"));
            List<Integer> employeeIds = targetEmployeeIds(body);

            Map<String, Object> data = messageNotificationService.send(
                    title, content, level, creatorId,
                    authentication.getName(), employeeIds);
            return success(data);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "下发消息失败：" + safeMessage(e));
        }
    }

    @GetMapping({"/messages", "/messages/notifications", "/messages/admin/list", "/message/admin/list"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> list(@RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer status,
                                  @RequestParam(required = false) Integer pageNum,
                                  @RequestParam(required = false) Integer pageSize,
                                  Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }

        try {
            return success(messageNotificationService.list(keyword, status, pageNum, pageSize));
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询消息失败：" + safeMessage(e));
        }
    }

    @GetMapping({"/messages/{notificationId}", "/message/admin/{notificationId}"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> detail(@PathVariable Long notificationId,
                                    Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }

        try {
            Map<String, Object> data = messageNotificationService.detail(notificationId);
            if (data == null) {
                return error(HttpStatus.NOT_FOUND, "消息不存在");
            }
            return success(data);
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询消息失败：" + safeMessage(e));
        }
    }

    @GetMapping({"/messages/{notificationId}/receipts", "/messages/admin/{notificationId}/receipts",
            "/message/admin/{notificationId}/receipts"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> receipts(@PathVariable Long notificationId,
                                      Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }

        try {
            return success(messageNotificationService.receipts(notificationId));
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询确认记录失败：" + safeMessage(e));
        }
    }

    @PostMapping({"/messages/{notificationId}/withdraw", "/message/admin/{notificationId}/withdraw"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> withdraw(@PathVariable Long notificationId,
                                      Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }

        try {
            boolean withdrawn = messageNotificationService.withdraw(notificationId);
            return withdrawn ? success(Collections.singletonMap("id", notificationId))
                    : error(HttpStatus.NOT_FOUND, "消息不存在或已撤回");
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "撤回消息失败：" + safeMessage(e));
        }
    }

    @GetMapping({"/messages/sessions", "/message/admin/sessions"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> sessions(@RequestParam(required = false) Integer userId,
                                      @RequestParam(required = false) Integer employeeId,
                                      @RequestParam(required = false) Boolean onlineOnly,
                                      Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }

        try {
            return success(messageNotificationService.sessions(
                    employeeId != null ? employeeId : userId, onlineOnly));
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询员工端连接失败：" + safeMessage(e));
        }
    }

    // ==================== 后台部门和独立消息员工名单 ====================

    /**
     * 注册页和员工端均可读取启用部门，无需后台账号。
     */
    @GetMapping({"/employee/departments", "/message/departments", "/messages/departments"})
    public ResponseEntity<?> publicDepartments() {
        try {
            return success(messageNotificationService.departments(true));
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询部门失败：" + safeMessage(e));
        }
    }

    @GetMapping({"/message/admin/departments", "/messages/admin/departments"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> adminDepartments(Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }
        return success(messageNotificationService.departments(false));
    }

    @PostMapping({"/message/admin/departments", "/messages/admin/departments"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> addDepartment(@RequestBody(required = false) Map<String, Object> body,
                                           Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }
        Map<String, Object> source = body == null ? Collections.emptyMap() : body;
        try {
            String name = text(source.get("name"));
            Integer sortOrder = integer(source.get("sortOrder"), "sortOrder", false);
            Integer status = integer(source.get("status"), "status", false);
            return success(messageNotificationService.addDepartment(name, sortOrder, status));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "新增部门失败：" + safeMessage(e));
        }
    }

    @PutMapping({"/message/admin/departments/{departmentId}", "/messages/admin/departments/{departmentId}"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> updateDepartment(@PathVariable Long departmentId,
                                              @RequestBody(required = false) Map<String, Object> body,
                                              Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }
        Map<String, Object> source = body == null ? Collections.emptyMap() : body;
        try {
            String name = source.containsKey("name") ? text(source.get("name")) : null;
            Integer sortOrder = integer(source.get("sortOrder"), "sortOrder", false);
            Integer status = integer(source.get("status"), "status", false);
            Map<String, Object> result = messageNotificationService.updateDepartment(
                    departmentId, name, sortOrder, status);
            return result == null ? error(HttpStatus.NOT_FOUND, "部门不存在") : success(result);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "修改部门失败：" + safeMessage(e));
        }
    }

    @DeleteMapping({"/message/admin/departments/{departmentId}", "/messages/admin/departments/{departmentId}"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> deleteDepartment(@PathVariable Long departmentId,
                                              Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }
        return messageNotificationService.deleteDepartment(departmentId)
                ? success(Collections.singletonMap("id", departmentId))
                : error(HttpStatus.NOT_FOUND, "部门不存在");
    }

    @GetMapping({"/message/admin/employees", "/messages/admin/employees"})
    @PreAuthorize("hasAnyAuthority('system:message:manage','system:auth:manage')")
    public ResponseEntity<?> employees(@RequestParam(required = false) Integer status,
                                       @RequestParam(required = false) Long departmentId,
                                       Authentication authentication) {
        if (resolveUserId(authentication) == null) {
            return unauthorized();
        }
        try {
            return success(messageNotificationService.employees(status, departmentId));
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询消息员工失败：" + safeMessage(e));
        }
    }

    // ==================== 员工端注册、连接和确认 ====================

    /**
     * 员工端连接服务器即注册。该接口不依赖 user_table，也不要求后台账号。
     */
    @PostMapping("/employee/register")
    public ResponseEntity<?> register(@RequestBody(required = false) Map<String, Object> body,
                                      HttpServletRequest request) {
        Map<String, Object> source = body == null ? Collections.emptyMap() : body;
        try {
            String name = text(source.get("name"));
            Long departmentId = longValue(source.get("departmentId"), "departmentId", true);
            String serverAddress = text(source.get("serverAddress"));
            String clientId = text(source.get("clientId"));
            String deviceName = text(source.get("deviceName"));
            String clientVersion = text(source.get("clientVersion"));

            Map<String, Object> data = messageNotificationService.registerEmployee(
                    name, departmentId, serverAddress, clientId, deviceName, clientVersion, clientIp(request));
            return success(data);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "员工注册失败：" + safeMessage(e));
        }
    }

    /**
     * 员工端启动时调用。身份只从注册返回的 opaque Bearer token 解析。
     */
    @PostMapping({"/employee/session", "/employee/session/init",
            "/messages/staff/initialize", "/message/staff/initialize", "/message/init"})
    public ResponseEntity<?> initialize(@RequestBody(required = false) Map<String, Object> body,
                                        HttpServletRequest request) {
        Map<String, Object> employee = employeeFromRequest(request);
        if (employee == null) {
            return unauthorizedEmployee();
        }

        try {
            Map<String, Object> source = body == null ? Collections.emptyMap() : body;
            String bodyClientId = clientId(source);
            String registeredClientId = text(employee.get("clientId"));
            if (bodyClientId == null || registeredClientId == null || !registeredClientId.equals(bodyClientId.trim())) {
                return error(HttpStatus.BAD_REQUEST, "clientId 与注册员工不匹配");
            }
            Integer employeeId = ((Number) employee.get("employeeId")).intValue();
            return success(messageNotificationService.initialize(
                    employeeId,
                    text(employee.get("employeeName")),
                    bodyClientId,
                    text(source.get("deviceName")),
                    text(source.get("clientVersion")),
                    clientIp(request)
            ));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "员工端初始化失败：" + safeMessage(e));
        }
    }

    @PostMapping({"/employee/session/heartbeat", "/messages/staff/heartbeat",
            "/message/staff/heartbeat"})
    public ResponseEntity<?> heartbeat(@RequestBody(required = false) Map<String, Object> body,
                                       HttpServletRequest request) {
        Map<String, Object> employee = employeeFromRequest(request);
        if (employee == null) {
            return unauthorizedEmployee();
        }

        try {
            Map<String, Object> source = body == null ? Collections.emptyMap() : body;
            Integer employeeId = ((Number) employee.get("employeeId")).intValue();
            return success(messageNotificationService.heartbeat(
                    employeeId, clientId(source), clientIp(request)));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "员工端心跳失败：" + safeMessage(e));
        }
    }

    @GetMapping({"/employee/notifications/pending", "/messages/staff/pending",
            "/message/staff/pending", "/employee/session/pending", "/message/pending"})
    public ResponseEntity<?> pending(HttpServletRequest request) {
        Map<String, Object> employee = employeeFromRequest(request);
        if (employee == null) {
            return unauthorizedEmployee();
        }

        try {
            Integer employeeId = ((Number) employee.get("employeeId")).intValue();
            return success(messageNotificationService.pending(employeeId));
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询待确认消息失败：" + safeMessage(e));
        }
    }

    /**
     * 员工端手动/启动/新消息触发的历史消息查询，默认只返回最近 5 条。
     */
    @GetMapping({"/employee/notifications/history", "/messages/staff/history",
            "/message/staff/history"})
    public ResponseEntity<?> history(@RequestParam(required = false) Integer limit,
                                     HttpServletRequest request) {
        Map<String, Object> employee = employeeFromRequest(request);
        if (employee == null) {
            return unauthorizedEmployee();
        }

        try {
            Integer employeeId = ((Number) employee.get("employeeId")).intValue();
            int safeLimit = limit == null ? 5 : limit;
            if (safeLimit < 1 || safeLimit > 5) {
                return error(HttpStatus.BAD_REQUEST, "历史消息条数只能是 1 到 5");
            }
            return success(messageNotificationService.history(employeeId, safeLimit));
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "查询历史消息失败：" + safeMessage(e));
        }
    }
    @PostMapping({"/employee/notifications/{notificationId}/ack",
            "/employee/notifications/{notificationId}/acknowledge",
            "/messages/staff/{notificationId}/ack",
            "/message/staff/{notificationId}/ack", "/message/ack/{notificationId}"})
    public ResponseEntity<?> acknowledge(@PathVariable Long notificationId,
                                         @RequestBody(required = false) Map<String, Object> body,
                                         HttpServletRequest request) {
        Map<String, Object> employee = employeeFromRequest(request);
        if (employee == null) {
            return unauthorizedEmployee();
        }

        try {
            Map<String, Object> source = body == null ? Collections.emptyMap() : body;
            Integer employeeId = ((Number) employee.get("employeeId")).intValue();
            boolean acknowledged = messageNotificationService.acknowledge(
                    notificationId, employeeId, clientId(source), clientIp(request));
            if (!acknowledged) {
                return error(HttpStatus.NOT_FOUND, "消息不存在或不属于当前员工");
            }
            Map<String, Object> result = new HashMap<>();
            result.put("id", notificationId);
            result.put("acknowledged", true);
            return success(result);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "确认消息失败：" + safeMessage(e));
        }
    }

    /** 兼容客户端将消息 ID 放在请求体中的确认调用。 */
    @PostMapping("/employee/notifications/ack")
    public ResponseEntity<?> acknowledgeBody(@RequestBody(required = false) Map<String, Object> body,
                                              HttpServletRequest request) {
        Map<String, Object> source = body == null ? Collections.emptyMap() : body;
        Object value = source.get("notificationId");
        if (value == null) {
            value = source.get("id");
        }
        Long notificationId;
        try {
            notificationId = value == null ? null : Long.valueOf(value.toString());
        } catch (NumberFormatException e) {
            return error(HttpStatus.BAD_REQUEST, "notificationId 必须是整数");
        }
        if (notificationId == null) {
            return error(HttpStatus.BAD_REQUEST, "notificationId 不能为空");
        }
        return acknowledge(notificationId, source, request);
    }

    // ==================== 工具方法 ====================

    private Integer resolveUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null) {
            return null;
        }
        return permissionService.findActiveUserIdByUsername(authentication.getName());
    }

    private Map<String, Object> employeeFromRequest(HttpServletRequest request) {
        String token = bearerToken(request);
        return messageNotificationService.employeeByToken(token);
    }

    private String bearerToken(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String value = request.getHeader("Authorization");
        if (value == null || !value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = value.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    private List<Integer> targetEmployeeIds(Map<String, Object> body) {
        String key = null;
        if (body.containsKey("employeeIds")) {
            key = "employeeIds";
        } else if (body.containsKey("targetEmployeeIds")) {
            key = "targetEmployeeIds";
        } else if (body.containsKey("targetUserIds")) {
            key = "targetUserIds";
        } else if (body.containsKey("userIds")) {
            key = "userIds";
        }
        if (key == null) {
            return null;
        }
        Object value = body.get(key);
        if (value != null && !(value instanceof List)) {
            throw new IllegalArgumentException(key + " 必须是整数数组");
        }
        return integerList(value, key);
    }

    private List<Integer> integerList(Object value, String field) {
        if (!(value instanceof List)) {
            return null;
        }
        List<Integer> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (item instanceof Number) {
                Number number = (Number) item;
                double decimal = number.doubleValue();
                long integral = number.longValue();
                if (Double.isNaN(decimal) || Double.isInfinite(decimal)
                        || decimal != Math.rint(decimal)
                        || integral <= 0 || integral > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException(field + " 必须是正整数数组");
                }
                result.add((int) integral);
            } else if (item != null && !item.toString().trim().isEmpty()) {
                try {
                    int parsed = Integer.parseInt(item.toString().trim());
                    if (parsed <= 0) {
                        throw new NumberFormatException();
                    }
                    result.add(parsed);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(field + " 必须是正整数数组");
                }
            }
        }
        return result;
    }

    private Integer integer(Object value, String field, boolean required) {
        if (value == null || value.toString().trim().isEmpty()) {
            if (required) {
                throw new IllegalArgumentException(field + " 不能为空");
            }
            return null;
        }
        try {
            int parsed = Integer.parseInt(value.toString().trim());
            if (parsed < 0) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " 必须是非负整数");
        }
    }

    private Long longValue(Object value, String field, boolean required) {
        if (value == null || value.toString().trim().isEmpty()) {
            if (required) {
                throw new IllegalArgumentException(field + " 不能为空");
            }
            return null;
        }
        try {
            long parsed = Long.parseLong(value.toString().trim());
            if (parsed <= 0) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " 必须是正整数");
        }
    }

    private String clientId(Map<String, Object> source) {
        String value = text(source.get("clientId"));
        return value == null ? text(source.get("deviceId")) : value;
    }

    private String text(Object value) {
        return value == null ? null : value.toString();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private ResponseEntity<Map<String, Object>> success(Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", data);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<Map<String, Object>> unauthorized() {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 401);
        response.put("message", "请先登录");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    private ResponseEntity<Map<String, Object>> unauthorizedEmployee() {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 401);
        response.put("message", "员工端未注册或登录已失效，请重新注册");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", status.value());
        response.put("message", message);
        return ResponseEntity.status(status).body(response);
    }

    private String safeMessage(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}

