package org.example.timing.control;

import org.example.timing.model.TimingProject;
import org.example.timing.model.TimingReport;
import org.example.timing.service.TimingService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/** 计时汇报、项目管理和汇总查询接口。 */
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

    /** 查询全部一级、二级计时项目，供项目选择和项目管理页面使用；HTTP：POST /api/timing/project/list。 */
    @PostMapping("/project/list")
    public Map<String, Object> listProjects(@RequestBody(required = false) Map<String, String> params) {
        String status = params == null ? null : params.get("enabled");
        Boolean enabledOnly = Boolean.TRUE;
        if ("all".equalsIgnoreCase(status)) enabledOnly = null;
        else if ("disabled".equalsIgnoreCase(status) || "false".equalsIgnoreCase(status)) enabledOnly = Boolean.FALSE;
        return success(service.projects(enabledOnly));
    }

    /** 新增一个一级或二级计时项目；HTTP：POST /api/timing/project/add。 */
    @PostMapping("/project/add")
    public Map<String, Object> addProject(@RequestBody TimingProject project) { service.addProject(project); return success(null); }

    /** 修改计时项目名称、父级、类别、作业环节或启用状态；HTTP：POST /api/timing/project/update。 */
    @PostMapping("/project/update")
    public Map<String, Object> updateProject(@RequestBody TimingProject project) { service.updateProject(project); return success(null); }

    /** 删除指定计时项目；HTTP：POST /api/timing/project/delete。 */
    @PostMapping("/project/delete")
    public Map<String, Object> deleteProject(@RequestBody Map<String, Integer> params) { service.deleteProject(params.get("id")); return success(null); }

    /** 提交员工一条计时汇报，并校验时间重叠和午休扣除规则；HTTP：POST /api/timing/report/add。 */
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

    /** 按员工和时间范围汇总二级项目、一级项目及总工时；HTTP：POST /api/timing/summary。 */
    @PostMapping("/summary")
    public Map<String, Object> summary(@RequestBody Map<String, String> params) {
        return success(service.summary(params.get("employee"), params.get("start"), params.get("end")));
    }

    /** 按员工和时间范围查询原始计时汇报记录；HTTP：POST /api/timing/report/list。 */
    @PostMapping("/report/list")
    public Map<String, Object> listReports(@RequestBody Map<String, String> params) {
        return success(service.reports(params.get("employee"), params.get("start"), params.get("end")));
    }

    /** 作废一条汇报记录，只将工时置零并保留后台历史记录；HTTP：POST /api/timing/report/void。 */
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

    /** 查询未隐藏的提交人及其岗位、岗位类型、组别信息；HTTP：POST /api/timing/person/list。 */
    @PostMapping("/person/list")
    public Map<String, Object> listSubmitters() {
        return success(service.submitters());
    }

    /** 提交人查询兼容接口，与 /person/list 返回相同数据；HTTP：POST /api/timing/submitter/list。 */
    @PostMapping("/submitter/list")
    public Map<String, Object> listSubmittersAlias() {
        return success(service.submitters());
    }

    /** 管理页包含隐藏员工，供恢复使用；其他名单查询仍排除隐藏员工。 */
    @PostMapping({"/person/manage/list", "/submitter/manage/list"})
    @PreAuthorize("hasAnyAuthority('system:page:timingPeople', '*')")
    public Map<String, Object> listManagedSubmitters() {
        return success(service.managedSubmitters());
    }

    @PostMapping({"/person/hide", "/submitter/hide"})
    @PreAuthorize("hasAnyAuthority('system:page:timingPeople', '*')")
    public Map<String, Object> hideSubmitter(@RequestBody Map<String, String> params) {
        return changeSubmitterVisibility(params, true);
    }

    @PostMapping({"/person/restore", "/submitter/restore"})
    @PreAuthorize("hasAnyAuthority('system:page:timingPeople', '*')")
    public Map<String, Object> restoreSubmitter(@RequestBody Map<String, String> params) {
        return changeSubmitterVisibility(params, false);
    }

    private Map<String, Object> changeSubmitterVisibility(Map<String, String> params, boolean hidden) {
        try {
            service.setSubmitterHidden(params == null ? null : params.get("name"), hidden);
            return success(null);
        } catch (IllegalArgumentException exception) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", exception.getMessage());
            return result;
        }
    }

    /** 修改提交人的岗位、岗位类型和组别；不存在时由提交服务创建；HTTP：POST /api/timing/person/update。 */
    @PostMapping("/person/update")
    public Map<String, Object> updateSubmitter(@RequestBody Map<String, String> params) {
        try {
            String name = params.get("name");
            if (name == null || name.trim().isEmpty()) {
                // employee is accepted as a compatibility alias used by the report form.
                name = params.get("employee");
            }
            service.updateSubmitter(name, params.get("position"), params.get("group"), params.get("positionType"));
            return success(null);
        } catch (IllegalArgumentException exception) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", exception.getMessage());
            return result;
        }
    }

    /** 提交人修改兼容接口，与 /person/update 执行相同操作；HTTP：POST /api/timing/submitter/update。 */
    @PostMapping("/submitter/update")
    public Map<String, Object> updateSubmitterAlias(@RequestBody Map<String, String> params) {
        return updateSubmitter(params);
    }
}
