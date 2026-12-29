package org.example.service;

import org.example.DTO.FabricLocationStocktakeRequest;
import org.example.repository.FabricLocationStocktakeRepository;
import org.example.repository.FabricLocationStocktakeRepository.State;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;
import static org.example.repository.FabricLocationStocktakeRepository.number;

@Service
public class FabricLocationStocktakeService {
    private final FabricLocationStocktakeRepository repo;
    public FabricLocationStocktakeService(FabricLocationStocktakeRepository repo) { this.repo = repo; }

    public Map<String,Object> list(FabricLocationStocktakeRequest r, String account) {
        if (r.pageNum < 1 || r.pageNum > 1000000 || r.pageSize < 1 || r.pageSize > 100)
            throw new IllegalArgumentException("每页支持1至100条记录");
        return repo.list(r, number(repo.user(account).get("user_id")));
    }
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Map<String,Object> importLocations(FabricLocationStocktakeRequest r, String account) {
        if (r.boxCodes == null || r.boxCodes.isEmpty() || r.boxCodes.size() > 1000)
            throw new IllegalArgumentException("每次请导入1至1000个库位");
        String actor = actor(repo.user(account));
        Set<String> codes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String box : r.boxCodes) codes.add(code(box));
        int added = 0;
        for (String box : codes) if (repo.importLocation(box, actor)) added++;
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("added",added); result.put("skipped",r.boxCodes.size()-added);
        return result;
    }
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public int create(FabricLocationStocktakeRequest r, String account) {
        if (r.boxCodes == null || r.boxCodes.isEmpty() || r.boxCodes.size() > 100 || r.userId == null)
            throw new IllegalArgumentException("请选择盘点人，并勾选1至100个已导入库位");
        String actor = actor(repo.user(account));
        String assignee = repo.assignee(r.userId);
        Set<String> codes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String code : r.boxCodes) codes.add(code(code));
        for (String box : codes) repo.create(box, r.userId, assignee, actor);
        return codes.size();
    }
    @Transactional(readOnly = true)
    public Map<String,Object> detail(FabricLocationStocktakeRequest r, String account) {
        Map<String,Object> task = repo.task(id(r), false);
        if (r.mine) owner(task, repo.user(account));
        return result(task, null);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Map<String,Object> act(String action, FabricLocationStocktakeRequest r, String account) {
        long id = id(r);
        Map<String,Object> user = repo.user(account);
        String actor = actor(user);
        Map<String,Object> task = repo.task(id, true);
        if (!"cancel".equals(action)) owner(task, user);
        String stage = task.get("status").toString();
        // 完成请求网络重试不重复修改库存、写流水。
        if ("finish".equals(action) && "completed".equals(stage)) return result(task, "任务已完成");
        if (r.revision == null || number(task.get("revision")) != r.revision)
            throw new IllegalArgumentException("任务已更新，请刷新后重试");
        if (Arrays.asList("completed", "cancelled").contains(stage)) throw new IllegalArgumentException("任务已结束");
        String box = task.get("box_code").toString();
        if ("cancel".equals(action)) {
            repo.stage(id, "cancelled", actor);
        } else if ("start".equals(action)) {
            requireStage(stage, "assigned");
            for (String code : new TreeSet<>(repo.boxCodes(box))) repo.addItem(id, code, true, repo.state(code));
            repo.stage(id, "scanning", actor);
        } else if ("scan".equals(action)) {
            requireStage(stage, "scanning");
            String code = code(r.fabricCode);
            Map<String,Object> item = find(repo.items(id), code);
            State current = repo.state(code);
            if (item == null) {
                repo.addItem(id, code, false, current);
            } else if (!current.signature.equals(item.get("baseline_state"))) {
                // 当前这次实物扫描就是对该编码的重新核验，同时清除过期重量草稿。
                repo.invalidate(id, code, current);
            }
            boolean extra = item == null || number(item.get("expected")) == 0 || !box.equalsIgnoreCase(current.box);
            repo.scan(id, code, extra, actor);
            repo.stage(id, "scanning", actor);
            String message = !current.known ? "编码不存在、已停用或重复，已记录异常，不能称重" :
                    extra ? "多货：系统原库位为 " + (current.box.isEmpty() ? "无原库位" : current.box) : "已扫描";
            return result(repo.task(id, false), message);
        } else if ("round2".equals(action)) {
            requireStage(stage, "scanning");
            if (reconcile(id, box, actor)) return result(repo.task(id, false), "库存有变动，相关记录已置顶，请重新核验后进入第二轮");
            List<Map<String,Object>> items = repo.items(id);
            boolean missing = items.stream().anyMatch(i -> number(i.get("scanned")) == 0);
            if (missing && !r.confirmMissing) throw new IllegalArgumentException("存在未扫描面料，请核对少货清单并二次确认");
            repo.confirmMissing(id);
            repo.stage(id, "weighing", actor);
        } else if ("back".equals(action)) {
            requireStage(stage, "weighing");
            repo.stage(id, "scanning", actor);
        } else if ("weigh".equals(action)) {
            requireStage(stage, "weighing");
            String code = code(r.fabricCode);
            Map<String,Object> item = find(repo.items(id), code);
            if (item == null || number(item.get("scanned")) != 1) throw new IllegalArgumentException("只能称重第一轮已扫描的面料");
            if (r.weight != null) validateWeight(r.weight);
            State state = repo.state(code);
            if (!state.signature.equals(item.get("baseline_state"))) {
                repo.invalidate(id, code, state);
                repo.stage(id, "scanning", actor);
                return result(repo.task(id, false), "该面料库存已变动，旧重量草稿已清除，请重新扫码核验");
            }
            if (r.weight != null && (!state.known || state.weight == null || state.box.contains("、")))
                throw new IllegalArgumentException("面料不存在、已停用、重量无效或存在多个原库位，暂不能称重");
            repo.weigh(id, code, r.weight, actor);
            repo.stage(id, "weighing", actor);
        } else if ("finish".equals(action)) {
            requireStage(stage, "weighing");
            if (reconcile(id, box, actor)) return result(repo.task(id, false), "库存有变动，本次未调整库位、未更新任何重量，请重新核验置顶记录");
            // 所有面料和库位关系已经在 reconcile 内锁定并验证，调整库位、称重及任务完成统一提交。
            int adjusted = 0;
            int unresolved = 0;
            for (Map<String,Object> item : repo.items(id)) {
                boolean scanned = number(item.get("scanned")) == 1;
                boolean extra = scanned && number(item.get("is_extra")) == 1;
                boolean missing = !scanned && number(item.get("missing_confirmed")) == 1;
                if (!scanned && !missing)
                    throw new IllegalArgumentException("存在未确认少货的面料，请返回第一轮核验");
                if (!extra && !missing && item.get("measured_weight") == null) continue;
                String code = item.get("fabric_code").toString();
                State state = repo.state(code);
                if (extra) {
                    if (!state.known || state.box.contains("、")) {
                        repo.noteLocationAdjustment(id, code, "面料档案无效或存在多个原库位，未自动上架");
                        unresolved++;
                    } else if (!box.equalsIgnoreCase(state.box)) {
                        repo.adjustLocation(id, code, state, box, actor);
                        adjusted++;
                        // 称重流水应记录自动调整后的实际库位。
                        if (item.get("measured_weight") != null) state = repo.state(code);
                    } else {
                        repo.noteLocationAdjustment(id, code, "系统库位已经正确，无需调整");
                    }
                } else if (missing) {
                    // 只解除当前盘点库位的关系，避免误下架已被移到其他库位的面料。
                    if (box.equalsIgnoreCase(state.box)) {
                        repo.adjustLocation(id, code, state, null, actor);
                        adjusted++;
                    } else if (state.box.contains("、")) {
                        repo.noteLocationAdjustment(id, code, "存在多个原库位，未自动下架");
                        unresolved++;
                    } else {
                        repo.noteLocationAdjustment(id, code, "系统已不在本次盘点库位，无需下架");
                    }
                }
                if (item.get("measured_weight") == null) continue;
                if (!scanned || number(item.get("known_code")) != 1)
                    throw new IllegalStateException("存在未核验的称重记录，请返回第一轮检查");
                if (!state.known || state.weight == null || state.box.contains("、")) throw new IllegalStateException("面料状态无效，请重新核验");
                repo.applyWeight(id, item, state, actor);
            }
            repo.stage(id, "completed", actor);
            return result(repo.task(id, false), "盘点已完成，自动调整库位 " + adjusted + " 卷" +
                    (unresolved > 0 ? "，" + unresolved + " 卷库位异常需人工核实" : ""));
        } else throw new IllegalArgumentException("不支持的盘点操作");
        return result(repo.task(id, false), null);
    }

    /** 保留首次快照；变动只更新核验基准，要求操作人重新核验，不直接覆盖最新库存。 */
    boolean reconcile(long id, String box, String actor) {
        Set<String> currentCodes = new TreeSet<>(repo.boxCodes(box));
        List<Map<String,Object>> items = repo.items(id);
        Set<String> existing = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        boolean changed = false;
        for (Map<String,Object> item : items) {
            String code = item.get("fabric_code").toString();
            existing.add(code);
            State current = repo.state(code);
            if (!current.signature.equals(item.get("baseline_state"))) {
                repo.invalidate(id, code, current); changed = true;
            }
        }
        for (String code : currentCodes) if (!existing.contains(code)) {
            State current = repo.state(code);
            repo.addItem(id, code, true, current);
            repo.invalidate(id, code, current); changed = true;
        }
        // 原先扫描过的多货若发生变动，也需要重新扫描或二次确认未找到。
        if (changed) repo.stage(id, "scanning", actor);
        return changed;
    }
    private Map<String,Object> result(Map<String,Object> task, String message) {
        List<Map<String,Object>> items = repo.items(((Number)task.get("id")).longValue());
        for (Map<String,Object> item : items) { item.remove("initial_state"); item.remove("baseline_state"); }
        Map<String,Object> result = new LinkedHashMap<>(); result.put("task",task); result.put("items",items); result.put("message",message); return result;
    }
    private Map<String,Object> find(List<Map<String,Object>> items, String code) {
        return items.stream().filter(i -> code.equalsIgnoreCase(i.get("fabric_code").toString())).findFirst().orElse(null);
    }
    private void owner(Map<String,Object> task, Map<String,Object> user) {
        if (number(task.get("user_id")) != number(user.get("user_id"))) throw new IllegalArgumentException("只能操作分配给自己的盘点任务");
    }
    private void requireStage(String actual, String expected) {
        if (!actual.equals(expected)) throw new IllegalArgumentException("任务阶段已变化，请刷新页面");
    }
    private long id(FabricLocationStocktakeRequest r) {
        if (r.taskId == null || r.taskId <= 0) throw new IllegalArgumentException("请选择有效任务"); return r.taskId;
    }
    private String code(String v) {
        if (v == null || v.trim().isEmpty() || v.trim().length() > 100) throw new IllegalArgumentException("编码不能为空且最多100字符");
        return v.trim();
    }
    private String actor(Map<String,Object> user) {
        return Objects.toString(user.get("nick_name"), "") + "(" + user.get("user_name") + ")";
    }
    public static void validateWeight(BigDecimal weight) {
        if (weight.signum() < 0 || weight.compareTo(new BigDecimal("99999999.999999")) > 0 || weight.stripTrailingZeros().scale() > 6)
            throw new IllegalArgumentException("重量必须是非负KG数值，最多6位小数且不超过99999999.999999");
    }
}
