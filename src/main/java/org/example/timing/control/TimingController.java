package org.example.timing.control;

import org.example.timing.model.TimingProject;
import org.example.timing.model.TimingReport;
import org.example.timing.service.TimingService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/timing")
public class TimingController {
    private final TimingService service;

    public TimingController(TimingService service) { this.service = service; }

    private Map<String, Object> success(Object data) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", data);
        return result;
    }

    @PostMapping("/project/list")
    public Map<String, Object> listProjects() { return success(service.projects()); }

    @PostMapping("/project/add")
    public Map<String, Object> addProject(@RequestBody TimingProject project) { service.addProject(project); return success(null); }

    @PostMapping("/project/update")
    public Map<String, Object> updateProject(@RequestBody TimingProject project) { service.updateProject(project); return success(null); }

    @PostMapping("/project/delete")
    public Map<String, Object> deleteProject(@RequestBody Map<String, Integer> params) { service.deleteProject(params.get("id")); return success(null); }

    @PostMapping("/report/add")
    public Map<String, Object> addReport(@RequestBody TimingReport report) {
        try {
            service.addReport(report);
            return success(null);
        } catch (IllegalArgumentException exception) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", exception.getMessage());
            return result;
        }
    }

    @PostMapping("/summary")
    public Map<String, Object> summary(@RequestBody Map<String, String> params) {
        return success(service.summary(params.get("employee"), params.get("start"), params.get("end")));
    }

    @PostMapping("/report/list")
    public Map<String, Object> listReports(@RequestBody Map<String, String> params) {
        return success(service.reports(params.get("employee"), params.get("start"), params.get("end")));
    }

    /** Void a report while keeping it in the backend history. */
    @PostMapping("/report/void")
    public Map<String, Object> voidReport(@RequestBody Map<String, Object> params) {
        try {
            Object rawId = params == null ? null : params.get("id");
            Integer id;
            if (rawId instanceof Number) {
                id = ((Number) rawId).intValue();
            } else if (rawId != null && !String.valueOf(rawId).trim().isEmpty()) {
                id = Integer.valueOf(String.valueOf(rawId).trim());
            } else {
                id = null;
            }
            service.voidReport(id);
            return success(null);
        } catch (NumberFormatException exception) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", "汇报记录id无效");
            return result;
        } catch (IllegalArgumentException exception) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", exception.getMessage());
            return result;
        }
    }

    /** List submitters for the PC role-maintenance page. */
    @PostMapping("/person/list")
    public Map<String, Object> listSubmitters() {
        return success(service.submitters());
    }

    /** Alias kept for clients that use the submitter terminology. */
    @PostMapping("/submitter/list")
    public Map<String, Object> listSubmittersAlias() {
        return success(service.submitters());
    }

    @PostMapping("/person/update")
    public Map<String, Object> updateSubmitter(@RequestBody Map<String, String> params) {
        try {
            String name = params.get("name");
            if (name == null || name.trim().isEmpty()) {
                // employee is accepted as a compatibility alias used by the report form.
                name = params.get("employee");
            }
            service.updateSubmitter(name, params.get("position"), params.get("group"));
            return success(null);
        } catch (IllegalArgumentException exception) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", exception.getMessage());
            return result;
        }
    }

    @PostMapping("/submitter/update")
    public Map<String, Object> updateSubmitterAlias(@RequestBody Map<String, String> params) {
        return updateSubmitter(params);
    }
}
