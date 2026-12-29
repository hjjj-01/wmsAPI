package org.example.timing.control;

import org.example.timing.service.TimingAttendanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/timing/attendance")
public class TimingAttendanceController {
    private final TimingAttendanceService service;

    public TimingAttendanceController(TimingAttendanceService service) { this.service = service; }

    /** Read-only attendance reconciliation; uses the same permission as the timing summary page. */
    @PostMapping("/check")
    @PreAuthorize("hasAnyAuthority('system:page:timingSummary', '*')")
    public ResponseEntity<Map<String, Object>> check(@RequestBody Map<String, String> params) {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            body.put("data", service.check(params.get("date")));
            body.put("code", 200);
            return ResponseEntity.ok(body);
        } catch (IllegalArgumentException e) {
            body.put("code", 400);
            body.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(body);
        } catch (IllegalStateException e) {
            body.put("code", 502);
            body.put("message", e.getMessage());
            return ResponseEntity.status(502).body(body);
        }
    }
}
