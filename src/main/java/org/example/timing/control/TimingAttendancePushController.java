package org.example.timing.control;

import org.example.timing.service.TimingAttendancePushService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

// 已停用计时汇报登记提醒的手动推送接口。保留原代码，避免继续暴露推送入口。
// @RestController
// @RequestMapping("/api/timing/attendance/push")
// @PreAuthorize("hasAnyAuthority('system:page:timingSummary', '*')")
public class TimingAttendancePushController {
    private final TimingAttendancePushService service;
    public TimingAttendancePushController(TimingAttendancePushService service) { this.service = service; }

    @PostMapping("/preview")
    public ResponseEntity<Map<String, Object>> preview(@RequestBody Map<String, String> input) {
        return respond(() -> service.preview(input.get("type"), input.get("date")));
    }

    @PostMapping("/send")
    public ResponseEntity<Map<String, Object>> send(@RequestBody Map<String, String> input, Authentication authentication) {
        return respond(() -> service.sendManual(input.get("type"), input.get("date"), input.get("requestId"),
                input.get("fingerprint"), authentication == null ? null : authentication.getName()));
    }

    private ResponseEntity<Map<String, Object>> respond(Supplier<Map<String, Object>> action) {
        Map<String, Object> body = new LinkedHashMap<>();
        int status;
        try {
            body.put("data", action.get()); body.put("code", 200); return ResponseEntity.ok(body);
        } catch (TimingAttendancePushService.PushConflictException e) {
            status = 409; body.put("message", e.getMessage());
        } catch (IllegalArgumentException e) {
            status = 400; body.put("message", e.getMessage());
        } catch (IllegalStateException e) {
            status = 502; body.put("message", e.getMessage());
        }
        body.put("code", status);
        return ResponseEntity.status(status).body(body);
    }
}
