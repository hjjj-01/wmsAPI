package org.example.service;

import org.example.DTO.FabricMaterialStocktakeRequest;
import org.example.repository.FabricLocationStocktakeRepository;
import org.example.repository.FabricLocationStocktakeRepository.State;
import org.example.repository.FabricMaterialStocktakeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

import static org.example.repository.FabricLocationStocktakeRepository.number;

@Service
public class FabricMaterialStocktakeService {
    private final FabricMaterialStocktakeRepository repo;
    private final FabricLocationStocktakeRepository inventory;

    public FabricMaterialStocktakeService(FabricMaterialStocktakeRepository repo, FabricLocationStocktakeRepository inventory) {
        this.repo = repo;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(FabricMaterialStocktakeRequest r, String account) {
        if (r.pageNum < 1 || r.pageNum > 1000000 || r.pageSize < 1 || r.pageSize > 100)
            throw new IllegalArgumentException("每页支持1至100条记录");
        return repo.list(r, number(inventory.user(account).get("user_id")));
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public int assign(FabricMaterialStocktakeRequest r, String account) {
        if (r.fabricNames == null || r.fabricNames.isEmpty() || r.fabricNames.size() > 100 || r.userId == null)
            throw new IllegalArgumentException("请勾选1至100种面料并选择盘点人");
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String name : r.fabricNames) {
            if (name == null || name.trim().isEmpty() || name.length() > 255)
                throw new IllegalArgumentException("面料名称无效");
            names.add(name);
        }
        String actor = actor(inventory.user(account));
        String assignee = inventory.assignee(r.userId);
        for (String name : names) repo.create(name, r.userId, assignee, actor);
        return names.size();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(FabricMaterialStocktakeRequest r, String account) {
        Map<String, Object> user = inventory.user(account);
        Map<String, Object> task = repo.task(taskId(r), false);
        if (r.mine) owner(task, user);
        return result(task, null);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> exportCompletedDetails(String account) {
        inventory.user(account);
        return repo.completedDetails();
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Map<String, Object> act(String action, FabricMaterialStocktakeRequest r, String account) {
        long id = taskId(r);
        Map<String, Object> user = inventory.user(account);
        String actor = actor(user);
        Map<String, Object> task = repo.task(id, true);
        if (!"cancel".equals(action)) owner(task, user);
        String stage = task.get("status").toString();
        String name = task.get("fabric_name").toString();
        if ("finish".equals(action) && "completed".equals(stage)) return result(task, "任务已完成");
        if (r.revision == null || r.revision != number(task.get("revision")))
            throw new IllegalArgumentException("任务已更新，请刷新后重试");
        if (Arrays.asList("completed", "cancelled").contains(stage)) throw new IllegalArgumentException("任务已结束");
        switch (action) {
            case "cancel":
                repo.stage(id, "cancelled", actor);
                break;
            case "start":
                requireStage(stage, "assigned");
                for (String code : codes(name)) repo.addItem(id, code, true, inventory.state(code));
                repo.stage(id, "scanning", actor);
                break;
            case "scan":
                requireActive(stage);
                return scan(id, name, r, actor);
            case "round2":
                // 保持旧版客户端的两轮操作可继续，新的页面直接完成整单。
                requireStage(stage, "scanning");
                if (reconcile(id, name, actor))
                    return result(repo.task(id, false), "在架清单或库存有变动，请重新核验标记的记录");
                confirmMissing(id, repo.items(id), r.confirmMissing);
                repo.stage(id, "weighing", actor);
                break;
            case "back":
                requireStage(stage, "weighing");
                repo.stage(id, "scanning", actor);
                break;
            case "weigh":
                requireActive(stage);
                return weigh(id, name, stage, r, actor);
            case "finish":
                requireActive(stage);
                if (reconcile(id, name, actor))
                    return result(repo.task(id, false), "盘点期间库存有变动，请重新核验后提交");
                List<Map<String, Object>> items = repo.items(id);
                confirmMissing(id, items, r.confirmMissing);
                for (Map<String, Object> item : items) {
                    if (item.get("measured_weight") == null) continue;
                    String code = item.get("fabric_code").toString();
                    State current = inventory.state(code);
                    if (number(item.get("scanned")) != 1 || !repo.isCurrent(name, code) || !canWeigh(current))
                        throw new IllegalStateException("存在无法核验的面料，请刷新任务");
                    repo.applyWeight(id, item, current, actor);
                }
                repo.stage(id, "completed", actor);
                return result(repo.task(id, false), "盘点已完成");
            default:
                throw new IllegalArgumentException("不支持的盘点操作");
        }
        return result(repo.task(id, false), null);
    }

    private Map<String, Object> scan(long id, String name, FabricMaterialStocktakeRequest r, String actor) {
        String code = code(r.fabricCode);
        if (!repo.isCurrent(name, code))
            throw new IllegalArgumentException("该编码不属于本次盘点面料的在架库存");
        Map<String, Object> item = find(id, code);
        State current = inventory.state(code);
        if (item == null) {
            repo.addItem(id, code, false, current);
        } else if (!current.signature.equals(item.get("baseline_state"))) {
            repo.invalidate(id, code, current);
        }
        repo.scan(id, code, item == null || number(item.get("expected")) == 0, actor);
        repo.stage(id, "scanning", actor);
        return result(repo.task(id, false), current.known ? "已扫描" : "编码停用或重复，已记录异常，不能核验数值");
    }

    private Map<String, Object> weigh(long id, String name, String stage, FabricMaterialStocktakeRequest r, String actor) {
        String code = code(r.fabricCode);
        Map<String, Object> item = find(id, code);
        if (item == null || number(item.get("scanned")) != 1)
            throw new IllegalArgumentException("只能核验已扫描的面料");
        if (r.weight != null && (r.weight.signum() < 0 || r.weight.stripTrailingZeros().scale() > 2 ||
                r.weight.compareTo(new BigDecimal("99999999.99")) > 0))
            throw new IllegalArgumentException("盘点数值必须非负，最多2位小数且不超过99999999.99");
        boolean inScope = repo.isCurrent(name, code);
        State current = inventory.state(code);
        if (!current.signature.equals(item.get("baseline_state")) || !inScope) {
            repo.invalidate(id, code, current);
            repo.stage(id, "scanning", actor);
            return result(repo.task(id, false), "该面料库存已变动，旧盘点数值已清除，请重新核验");
        }
        if (r.weight != null && !canWeigh(current))
            throw new IllegalArgumentException("面料档案、库存数值或库位关系异常，暂不能核验数值");
        repo.weigh(id, code, r.weight, actor);
        // 保存单卷称重草稿后仍处于原作业阶段，可以继续扫码。
        repo.stage(id, stage, actor);
        return result(repo.task(id, false), null);
    }

    private void confirmMissing(long id, List<Map<String, Object>> items, boolean confirmed) {
        boolean unconfirmed = items.stream().anyMatch(i ->
                number(i.get("scanned")) == 0 && number(i.get("missing_confirmed")) == 0);
        if (!unconfirmed) return;
        if (!confirmed) throw new IllegalArgumentException("存在未扫描面料，请核对清单并确认少货");
        repo.confirmMissing(id);
    }

    // 原始快照始终保留，新增在架面料纳入任务，移动或数值变化会清除受影响的扫描及称重草稿。
    private boolean reconcile(long id, String name, String actor) {
        Set<String> currentCodes = codes(name);
        Set<String> existing = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        boolean changed = false;
        for (Map<String, Object> item : repo.items(id)) {
            String code = item.get("fabric_code").toString();
            existing.add(code);
            State current = inventory.state(code);
            if (!current.signature.equals(item.get("baseline_state"))) {
                repo.invalidate(id, code, current);
                changed = true;
            }
        }
        for (String code : currentCodes) {
            if (existing.contains(code)) continue;
            State current = inventory.state(code);
            repo.addItem(id, code, true, current);
            repo.invalidate(id, code, current);
            changed = true;
        }
        if (changed) repo.stage(id, "scanning", actor);
        return changed;
    }

    private Set<String> codes(String name) {
        Set<String> codes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        codes.addAll(repo.currentCodes(name));
        return codes;
    }

    private boolean canWeigh(State state) {
        return state.known && state.weight != null && state.unit != null && !state.unit.trim().isEmpty() &&
                state.box != null && !state.box.trim().isEmpty() && !state.box.contains("、");
    }

    private Map<String, Object> find(long id, String code) {
        return repo.items(id).stream().filter(i -> code.equalsIgnoreCase(i.get("fabric_code").toString())).findFirst().orElse(null);
    }

    private Map<String, Object> result(Map<String, Object> task, String message) {
        List<Map<String, Object>> items = repo.items(((Number) task.get("id")).longValue());
        for (Map<String, Object> item : items) {
            item.remove("initial_state");
            item.remove("baseline_state");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("task", task);
        result.put("items", items);
        result.put("message", message);
        return result;
    }

    private long taskId(FabricMaterialStocktakeRequest r) {
        if (r.taskId == null || r.taskId <= 0) throw new IllegalArgumentException("请选择有效任务");
        return r.taskId;
    }

    private String code(String value) {
        if (value == null || value.trim().isEmpty() || value.trim().length() > 255)
            throw new IllegalArgumentException("请输入有效面料编码");
        return value.trim();
    }

    private void owner(Map<String, Object> task, Map<String, Object> user) {
        if (number(task.get("user_id")) != number(user.get("user_id")))
            throw new IllegalArgumentException("只能操作分配给自己的任务");
    }

    private void requireStage(String actual, String expected) {
        if (!expected.equals(actual)) throw new IllegalArgumentException("任务阶段已变化，请刷新页面");
    }

    private void requireActive(String stage) {
        if (!"scanning".equals(stage) && !"weighing".equals(stage))
            throw new IllegalArgumentException("请先开始盘点");
    }

    private String actor(Map<String, Object> user) {
        return Objects.toString(user.get("nick_name"), "") + "(" + user.get("user_name") + ")";
    }
}
