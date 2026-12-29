package org.example.service;

import org.example.model.Accessories;
import org.example.model.OriginOrder;
import org.example.repository.LasenyunOmsTodoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Fetches the OMS BOM and creates one FL source order. */
@Service
public class LasenyunOmsBuildService {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RestTemplate restTemplate;
    private final LasenyunOmsAuthService authService;
    private final LasenyunOmsTodoRepository todoRepository;
    private final AccessoriesService accessoriesService;
    private final String baseUrl;

    public LasenyunOmsBuildService(RestTemplate restTemplate,
                                   LasenyunOmsAuthService authService,
                                   LasenyunOmsTodoRepository todoRepository,
                                   AccessoriesService accessoriesService,
                                   @Value("${lasenyun.oms.base-url:https://www.lasenyun.com}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.authService = authService;
        this.todoRepository = todoRepository;
        this.accessoriesService = accessoriesService;
        this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
    }

    @Transactional
    public Map<String, Object> build(long todoId, String operator) {
        Map<String, Object> todo = todoRepository.findById(todoId);
        if (todo == null) throw new IllegalArgumentException("待办记录不存在");
        String status = text(todo.get("todo_status"));
        if ("BUILT".equals(status) || "FILLED".equals(status)) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("alreadyBuilt", true);
            result.put("sourceOrderId", todo.get("target_source_order_id"));
            return result;
        }
        if ("LOGGED".equals(status)) {
            throw new IllegalStateException("该待办是排单变更消息，仅作记录，不需要建单");
        }
        String sourceNo = text(todo.get("production_order_no"));
        if (sourceNo.isEmpty()) throw new IllegalStateException("待办缺少 OMS 生产单号，无法建单");

        Long existing = todoRepository.findSourceOrderId(sourceNo);
        if (existing != null) {
            // 生产单已存在：若本条是合同签订消息，顺手把合同签订时间补上，现场无需再操作。
            if (isContractTodo(todo)) applyContractDate(existing.intValue(), todo);
            todoRepository.markBuildSuccess(todoId, operator, existing);
            return result(existing, true, 0);
        }

        String token = authService.getAccessToken();
        Map<String, Object> summary = fetchSummary(token, sourceNo);
        String suppId = text(summary.get("suppId"));
        String skuPoId = text(summary.get("skuPoId"));
        if (suppId.isEmpty() || skuPoId.isEmpty()) {
            throw new IllegalStateException("OMS 生产单未返回供应商或生产单 ID");
        }
        List<Map<String, Object>> rows = fetchDetails(token, suppId, skuPoId);
        if (rows.isEmpty()) throw new IllegalStateException("OMS 未返回辅料明细，暂不能建单");
        // 汇总接口的 mainAccessoriesPoPlanId 常为空，先按生产单号回查主辅料计划，再决定是否报错。
        String mainPlanId = resolveMainPlanId(token, summary, sourceNo);
        if (mainPlanId.isEmpty()) {
            throw new IllegalStateException("OMS生产单汇总与主辅料计划均未返回 mainAccessoriesPoPlanId，无法查询辅料库存展开数据");
        }
        List<Map<String, Object>> omsInventoryRows = fetchExpandDetails(token, mainPlanId, skuPoId);
        if (omsInventoryRows.isEmpty()) {
            String fallbackPlanId = fetchMainPlanId(token, sourceNo);
            if (!fallbackPlanId.isEmpty() && !fallbackPlanId.equals(mainPlanId)) {
                mainPlanId = fallbackPlanId;
                omsInventoryRows = fetchExpandDetails(token, mainPlanId, skuPoId);
            }
        }
        if (omsInventoryRows.isEmpty()) {
            throw new IllegalStateException("OMS未返回辅料库存展开数据：mainAccessoriesPoPlanId="
                    + mainPlanId + "，skuPoId=" + skuPoId);
        }

        OriginOrder order = new OriginOrder();
        order.setSourceNo(sourceNo);
        order.setTargetStyle(text(todo.get("spu_name")).isEmpty()
                ? text(summary.get("spuName")) : text(todo.get("spu_name")));
        order.setCount(decimalText(todo.get("quantity")).isEmpty()
                ? decimalText(summary.get("purchaseSum")) : decimalText(todo.get("quantity")));
        String factory = text(todo.get("supplier_name")).isEmpty()
                ? text(summary.get("suppName")) : text(todo.get("supplier_name"));
        order.setFactory(factory);
        order.setCreateTime(LocalDateTime.now().format(TIME));
        // 时效时间：排单消息写「排单时间」，合同签订消息写「合同签订时间」，两者互不覆盖。
        applyTimingFields(order, todo, summary);
        order.setCreateOperator(operator == null || operator.trim().isEmpty() ? "OMS自动建单" : operator);
        order.setRemark(factory.isEmpty() ? "OMS自动建单" : factory + " OMS自动建单");
        // CPE 印字磨砂透明拉扣袋要按白系（正白/纯白/白色）件数拆成（新）/（旧）两行，白系数取一次即可。
        BigDecimal cpeWhiteQty = null;
        boolean cpeWhiteLoaded = false;
        List<Accessories> accessories = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Accessories accessory = toAccessory(row, findOmsInventoryRow(row, omsInventoryRows));
            if (isCpeBag(accessory.getFlName())) {
                if (!cpeWhiteLoaded) {
                    cpeWhiteQty = loadCpeWhiteQuantity(token, skuPoId);
                    cpeWhiteLoaded = true;
                }
                accessories.addAll(splitCpeBag(accessory, cpeWhiteQty));
            } else {
                accessories.add(accessory);
            }
        }
        order.setAccessoriesList(accessories);
        if (!accessoriesService.addSourceOrder(order)) {
            throw new IllegalStateException("辅料生产单写入失败");
        }
        Long sourceId = todoRepository.findSourceOrderId(sourceNo);
        if (sourceId == null) throw new IllegalStateException("生产单已写入但未能获取生产单 ID");
        todoRepository.markBuildSuccess(todoId, order.getCreateOperator(), sourceId);
        return result(sourceId, false, accessories.size());
    }

    /** OMS 合同签订消息模板（用于区分「合同签订时间」与「排单时间」）。 */
    private static final String CONTRACT_TEMPLATE = "SCM_SKU_CONTRACT_STAMP";
    private static final String CPE_BAG_NAME = "CPE印字磨砂透明拉扣袋";
    private static final String CPE_BAG_NEW_NAME = "CPE印字磨砂透明拉扣袋（新）";
    private static final String CPE_BAG_OLD_NAME = "CPE印字磨砂透明拉扣袋（旧）";

    private boolean isCpeBag(String materialName) {
        return materialName != null && CPE_BAG_NAME.equals(materialName.trim());
    }

    private boolean isWhiteColor(String color) {
        return "正白".equals(color) || "纯白".equals(color) || "白色".equals(color);
    }

    /** 取该生产单白系（正白/纯白/白色）所有尺码的生产数量合计，作为「（新）」CPE 袋的数量。 */
    private BigDecimal loadCpeWhiteQuantity(String token, String skuPoId) {
        if (skuPoId.isEmpty()) return BigDecimal.ZERO;
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/admin-api/scm/sku-po-dt/skuList")
                .queryParam("skuPoId", skuPoId)
                .build().toUriString();
        List<Map<String, Object>> skuRows = rowsFlexible(request(url, token));
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> row : skuRows) {
            if (!isWhiteColor(text(row.get("color")))) continue;
            BigDecimal qty = decimal(row.get("purchaseQty"));
            if (qty != null && qty.signum() > 0) total = total.add(qty);
        }
        return total;
    }

    /**
     * 把 CPE 拉扣袋拆成（新）/（旧）两行：新 = min(白系件数, 原值)，旧 = 原值 - 新，
     * 需求数/仓库发数/占用数三列按同一规则各自拆；数量为 0 的行不生成。
     */
    private List<Accessories> splitCpeBag(Accessories source, BigDecimal whiteQty) {
        List<Accessories> result = new ArrayList<>();
        BigDecimal cap = whiteQty == null ? BigDecimal.ZERO : whiteQty;
        Accessories fresh = copyForCpe(source, CPE_BAG_NEW_NAME);
        fresh.setDemand(minValue(source.getDemand(), cap));
        fresh.setStockNumber(minValue(source.getStockNumber(), cap));
        fresh.setOccupyNumber(minValue(source.getOccupyNumber(), cap));
        Accessories old = copyForCpe(source, CPE_BAG_OLD_NAME);
        old.setDemand(restValue(source.getDemand(), fresh.getDemand()));
        old.setStockNumber(restValue(source.getStockNumber(), fresh.getStockNumber()));
        old.setOccupyNumber(restValue(source.getOccupyNumber(), fresh.getOccupyNumber()));
        if (fresh.getDemand().signum() > 0) result.add(fresh);
        if (old.getDemand().signum() > 0) result.add(old);
        return result;
    }

    private Accessories copyForCpe(Accessories source, String materialName) {
        Accessories target = new Accessories();
        target.setFlName(materialName);
        target.setFlColor(source.getFlColor());
        target.setFlType(source.getFlType());
        target.setDirectNumber(BigDecimal.ZERO);
        target.setMineNumber(BigDecimal.ZERO);
        return target;
    }

    private BigDecimal minValue(BigDecimal value, BigDecimal cap) {
        if (value == null || value.signum() <= 0) return BigDecimal.ZERO;
        BigDecimal capped = cap == null || cap.signum() < 0 ? BigDecimal.ZERO : cap;
        return value.min(capped);
    }

    private BigDecimal restValue(BigDecimal value, BigDecimal taken) {
        if (value == null) return BigDecimal.ZERO;
        BigDecimal rest = value.subtract(taken == null ? BigDecimal.ZERO : taken);
        return rest.signum() < 0 ? BigDecimal.ZERO : rest;
    }

    /** 手动核验生产单：刷新 OMS 占用数与仓库发数（asLoadQty），已生成出库明细的辅料不覆盖。 */
    @Transactional
    public Map<String, Object> refreshSourceOrderInventory(Integer sourceOrderId) {
        OriginOrder query = new OriginOrder();
        query.setMainId(sourceOrderId);
        List<Accessories> details = accessoriesService.getSourceOrderDetail(query);
        if (details.isEmpty()) throw new IllegalStateException("生产单没有辅料明细");
        // 手工建单（模版导入，没有任何 OMS 数）：跳过 OMS 核验，
        // 避免把人工填的仓库发数覆盖成 OMS 值，出库直接按仓库发数。
        if (accessoriesService.isManualSourceOrder(sourceOrderId)) {
            Map<String, Object> manualResult = new LinkedHashMap<>();
            manualResult.put("sourceOrderId", sourceOrderId);
            manualResult.put("manual", true);
            manualResult.put("updated", 0);
            manualResult.put("skippedGenerated", 0);
            manualResult.put("message", "该生产单为手工建单（无 OMS 数），已跳过 OMS 核验，出库按仓库发数");
            manualResult.put("details", details);
            return manualResult;
        }
        String sourceNo = findSourceNo(details, sourceOrderId);
        String token = authService.getAccessToken();
        Map<String, Object> summary = fetchSummary(token, sourceNo);
        String mainPlanId = resolveMainPlanId(token, summary, sourceNo);
        String suppId = text(summary.get("suppId"));
        String skuPoId = text(summary.get("skuPoId"));
        // 仓库发数来自主辅料计划明细（load-page）的 asLoadQty
        List<Map<String, Object>> loadRows = suppId.isEmpty() || skuPoId.isEmpty()
                ? Collections.emptyList() : fetchDetails(token, suppId, skuPoId);
        List<Map<String, Object>> omsRows = fetchExpandDetails(token, mainPlanId, skuPoId);
        if (omsRows.isEmpty()) {
            String fallbackPlanId = fetchMainPlanId(token, sourceNo);
            if (!fallbackPlanId.isEmpty() && !fallbackPlanId.equals(mainPlanId)) {
                omsRows = fetchExpandDetails(token, fallbackPlanId, skuPoId);
            }
        }
        if (omsRows.isEmpty()) throw new IllegalStateException("OMS未返回辅料库存展开数据，暂不能核验");
        int updated = 0;
        int skipped = 0;
        for (Accessories detail : details) {
            if (accessoriesService.hasGeneratedOutboundForSourceDetail(sourceOrderId, detail.getFlCode())) {
                skipped++;
                continue;
            }
            Map<String, Object> oms = findOmsInventoryRow(detail, omsRows);
            Map<String, Object> loadRow = findLoadRow(detail, loadRows);
            BigDecimal asLoadQty = loadRow == null ? null : decimal(loadRow.get("asLoadQty"));
            if (asLoadQty == null && oms == null) continue;
            BigDecimal stockNumber = asLoadQty != null
                    ? asLoadQty.max(BigDecimal.ZERO)
                    : omsReleaseQuantity(oms, detail.getDemand());
            BigDecimal occupyNumber = oms == null ? BigDecimal.ZERO
                    : nonNegative(decimal(oms.get("occupyQty")));
            updated += accessoriesService.updateSourceDetailOmsNumbers(detail.getId(), stockNumber, occupyNumber);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sourceOrderId", sourceOrderId);
        result.put("updated", updated);
        result.put("skippedGenerated", skipped);
        result.put("details", accessoriesService.getSourceOrderDetail(query));
        return result;
    }

    private String findSourceNo(List<Accessories> details, Integer sourceOrderId) {
        // 通过来源明细查询无法携带单号，单独查询生产单由仓储层提供的轻量接口完成。
        String sourceNo = accessoriesService.findSourceNoById(sourceOrderId);
        if (sourceNo == null || sourceNo.trim().isEmpty()) {
            throw new IllegalStateException("未找到生产单号");
        }
        return sourceNo;
    }

    private Map<String, Object> fetchSummary(String token, String sourceNo) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/admin-api/scm/sku-po/accessoriesAndMaterialPage")
                .queryParam("pageNo", 1).queryParam("pageSize", 50)
                .queryParam("skuPoNo", sourceNo).queryParam("cutStatus", false)
                .build().toUriString();
        List<Map<String, Object>> rows = rows(request(url, token));
        if (rows.isEmpty()) throw new IllegalStateException("OMS 未找到生产单汇总信息：" + sourceNo);
        return rows.get(0);
    }

    private List<Map<String, Object>> fetchDetails(String token, String suppId, String skuPoId) {
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        final int pageSize = 100;
        for (int page = 1; page <= 20; page++) {
            String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/admin-api/scm/main-accessories-po-plan-dt/load-page")
                    .queryParam("pageNo", page).queryParam("pageSize", pageSize)
                    .queryParam("suppId", suppId).queryParam("skuPoId", skuPoId)
                    .build().toUriString();
            List<Map<String, Object>> pageRows = rows(request(url, token));
            if (!addNewRows(pageRows, result, seen)) break;
            if (pageRows.size() < pageSize) break;
        }
        return result;
    }

    /**
     * 取主辅料计划 ID：优先用生产单汇总返回的值；该字段在 OMS 侧常为 null，
     * 此时按生产单号回查主辅料计划，避免误判为“缺少字段”而直接中断建单。
     */
    private String resolveMainPlanId(String token, Map<String, Object> summary, String sourceNo) {
        String planId = text(summary.get("mainAccessoriesPoPlanId"));
        if (!planId.isEmpty()) return planId;
        return fetchMainPlanId(token, sourceNo);
    }

    /** 汇总接口偶尔返回的计划记录不完整时，按生产单号回查主辅料计划。 */
    private String fetchMainPlanId(String token, String sourceNo) {
        for (Map<String, Object> row : fetchPlanRows(token, sourceNo)) {
            String planId = text(row.get("mainAccessoriesPoPlanId"));
            if (!planId.isEmpty()) return planId;
        }
        return "";
    }

    private List<Map<String, Object>> fetchPlanRows(String token, String sourceNo) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/admin-api/scm/main-accessories-po-plan/page")
                .queryParam("pageNo", 1).queryParam("pageSize", 50)
                .queryParam("skuPoNo", sourceNo).queryParam("cutStatus", false)
                .build().toUriString();
        return rows(request(url, token));
    }

    /**
     * 时效时间落库规则：
     * - 合同签订消息 → 写 plan_order_date（合同签订时间）；
     * - 排单消息 → 写 schedule_time（排单时间），plan_order_date 留空，等合同签订消息回填。
     * 消息时间取不到时回退 OMS 生产单创建时间。
     */
    private void applyTimingFields(OriginOrder order, Map<String, Object> todo, Map<String, Object> summary) {
        String messageTime = normalizeDateTime(formatDateTime(todo.get("source_create_time")));
        if (messageTime.isEmpty()) messageTime = normalizeDateTime(text(summary.get("createTime")));
        if (isContractTodo(todo)) {
            order.setPlanOrderDate(messageTime.isEmpty() ? null : messageTime);
            order.setScheduleTime(null);
        } else {
            order.setPlanOrderDate(null);
            order.setScheduleTime(messageTime.isEmpty() ? null : messageTime);
        }
    }

    private boolean isContractTodo(Map<String, Object> todo) {
        return CONTRACT_TEMPLATE.equals(text(todo.get("source_template_code")));
    }

    /** 把合同签订消息的时间写入生产单的「合同签订时间」plan_order_date。 */
    private boolean applyContractDate(Integer sourceOrderId, Map<String, Object> todo) {
        if (sourceOrderId == null) return false;
        String messageTime = normalizeDateTime(formatDateTime(todo.get("source_create_time")));
        if (messageTime.isEmpty()) return false;
        return accessoriesService.updateSourceOrderPlanOrderDate(sourceOrderId, messageTime);
    }

    /**
     * 手动回填合同签订时间：把该合同签订待办的消息时间写入对应生产单。
     * 用于「合同签订消息来了但生产单还没建」的场景——现场先建单，再点回填。
     */
    @Transactional
    public Map<String, Object> backfillContractDate(long todoId, String operator) {
        Map<String, Object> todo = todoRepository.findById(todoId);
        if (todo == null) throw new IllegalArgumentException("待办记录不存在");
        if (!isContractTodo(todo)) throw new IllegalStateException("只有合同签订消息才需要回填合同签订时间");
        String sourceNo = text(todo.get("production_order_no"));
        if (sourceNo.isEmpty()) {
            throw new IllegalStateException("待办未匹配到生产单号，请先按款号手工建单后再回填");
        }
        Long existing = todoRepository.findSourceOrderId(sourceNo);
        if (existing == null) {
            throw new IllegalStateException("辅料系统还没有生产单 " + sourceNo + "，请先建单后再回填合同签订时间");
        }
        if (!applyContractDate(existing.intValue(), todo)) {
            throw new IllegalStateException("该待办缺少消息时间，无法回填合同签订时间");
        }
        todoRepository.markFilled(todoId, operator, existing);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sourceOrderId", existing);
        result.put("productionOrderNo", sourceNo);
        result.put("contractDate", normalizeDateTime(formatDateTime(todo.get("source_create_time"))));
        return result;
    }

    /** 统一成 yyyy-MM-dd HH:mm:ss：只有日期补 00:00:00，毫秒时间戳则换算。 */
    private String normalizeDateTime(String value) {
        String textValue = formatDateTime(value);
        if (textValue.isEmpty()) return "";
        if (textValue.matches("\\d{13}")) {
            return java.time.Instant.ofEpochMilli(Long.parseLong(textValue))
                    .atZone(java.time.ZoneId.of("Asia/Shanghai"))
                    .format(TIME);
        }
        if (textValue.matches("\\d{10}")) {
            return java.time.Instant.ofEpochSecond(Long.parseLong(textValue))
                    .atZone(java.time.ZoneId.of("Asia/Shanghai"))
                    .format(TIME);
        }
        if (textValue.length() == 10) return textValue + " 00:00:00";
        return textValue;
    }

    private List<Map<String, Object>> fetchExpandDetails(String token, String mainPlanId, String skuPoId) {
        if (mainPlanId.isEmpty() || skuPoId.isEmpty()) return Collections.emptyList();
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        // OMS 该接口按 pageSize=10 使用；使用过大的 pageSize 在部分环境会返回空数据。
        final int pageSize = 10;
        for (int page = 1; page <= 100; page++) {
            String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/admin-api/scm/main-accessories-po-plan-dt/getExpandDtList")
                    .queryParam("pageNo", page).queryParam("pageSize", pageSize)
                    .queryParam("mainAccessoriesPoPlanId", mainPlanId)
                    .queryParam("planType", 1).queryParam("skuPoId", skuPoId)
                    .build().toUriString();
            List<Map<String, Object>> pageRows = rowsFlexible(request(url, token));
            // OMS 该接口可能忽略 pageNo 直接返回全量：本页没有新增数据即视为取完，
            // 否则会空转 100 页（约 50 秒），前端 10 秒超时会误报“自动建单失败”。
            if (!addNewRows(pageRows, result, seen)) break;
            if (pageRows.size() < pageSize) break;
        }
        return result;
    }

    /** 按行唯一标识追加新行，返回本页是否带来了新数据。 */
    private boolean addNewRows(List<Map<String, Object>> pageRows, List<Map<String, Object>> target, Set<String> seen) {
        boolean added = false;
        for (Map<String, Object> row : pageRows) {
            if (seen.add(omsRowKey(row))) {
                target.add(row);
                added = true;
            }
        }
        return added;
    }

    /** OMS 行唯一标识：优先用计划明细 ID，缺失时用 物料+颜色+规格+需求+供应商 兜底。 */
    private String omsRowKey(Map<String, Object> row) {
        String id = text(row.get("accessoriesPoPlanDtId"));
        if (!id.isEmpty()) return id;
        return key(text(row.get("materialName")), text(row.get("color")), text(row.get("specs")))
                + "\u0001" + text(row.get("demandQuantity")) + "\u0001" + text(row.get("suppId"));
    }

    private Accessories toAccessory(Map<String, Object> row, Map<String, Object> omsInventory) {
        String name = text(row.get("materialName"));
        if (name.isEmpty()) throw new IllegalStateException("OMS 辅料明细缺少辅料名称");
        BigDecimal demand = decimal(row.get("demandQuantity"));
        if (demand == null || demand.signum() < 0) throw new IllegalStateException("辅料【" + name + "】需求数量无效");
        Accessories a = new Accessories();
        a.setFlName(name);
        a.setFlColor(text(row.get("color")));
        a.setFlType(text(row.get("specs")));
        a.setDemand(demand);
        // 仓库发数取 OMS「仓库备料总数」asLoadQty：因存在最低起送，该数可能大于需求数，
        // 出库以仓库发数为准，因此不按需求数截断；asLoadQty 缺失时才回退到 OMS 可发量。
        BigDecimal asLoadQty = decimal(row.get("asLoadQty"));
        if (asLoadQty == null) {
            a.setStockNumber(omsInventory == null ? BigDecimal.ZERO : omsReleaseQuantity(omsInventory, demand));
        } else {
            a.setStockNumber(asLoadQty.max(BigDecimal.ZERO));
        }
        // OMS 占用数取库存展开接口的 occupyQty
        a.setOccupyNumber(omsInventory == null ? BigDecimal.ZERO
                : nonNegative(decimal(omsInventory.get("occupyQty"))));
        a.setDirectNumber(BigDecimal.ZERO);
        a.setMineNumber(BigDecimal.ZERO);
        return a;
    }

    private BigDecimal nonNegative(BigDecimal value) {
        return value == null || value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    private BigDecimal omsReleaseQuantity(Map<String, Object> row, BigDecimal demand) {
        // OMS 仍有待预分配记录时，不能因为“自有量”或 WMS 实物库存存在就提前作业。
        // 只有 OMS 明确释放给本生产单的数量才进入辅料系统的可发数量。
        if (Boolean.TRUE.equals(booleanValue(row.get("hasPendingPreAllocate")))) {
            return BigDecimal.ZERO;
        }
        BigDecimal available = decimal(row.get("availableQtyFree"));
        if (available == null) available = decimal(row.get("availableQty"));
        if (available == null) available = BigDecimal.ZERO;
        if (available.signum() < 0) available = BigDecimal.ZERO;
        // 以 OMS 为准，只有本次需求在 OMS 中完整可供应时才允许仓库作业；
        // 不把“部分 OMS 库存”误当成可发，避免 WMS 先发后又被采购状态卡住。
        return demand == null || available.compareTo(demand) >= 0 ? available.min(demand == null ? available : demand) : BigDecimal.ZERO;
    }

    private Boolean booleanValue(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean) return (Boolean) value;
        String text = text(value);
        return "true".equalsIgnoreCase(text) || "1".equals(text) || "Y".equalsIgnoreCase(text);
    }

    private Map<String, Object> findOmsInventoryRow(Map<String, Object> source, List<Map<String, Object>> omsRows) {
        String key = key(text(source.get("materialName")), text(source.get("color")), text(source.get("specs")));
        for (Map<String, Object> row : omsRows) {
            if (key.equals(key(text(row.get("materialName")), text(row.get("color")), text(row.get("specs"))))) return row;
        }
        return null;
    }

    private Map<String, Object> findOmsInventoryRow(Accessories source, List<Map<String, Object>> omsRows) {
        String key = key(source.getFlName(), source.getFlColor(), source.getFlType());
        for (Map<String, Object> row : omsRows) {
            if (key.equals(key(text(row.get("materialName")), text(row.get("color")), text(row.get("specs"))))) return row;
        }
        return null;
    }

    /** 主辅料计划明细（load-page）与展开行同构，按 名称+颜色+规格 匹配。 */
    private Map<String, Object> findLoadRow(Accessories source, List<Map<String, Object>> loadRows) {
        return findOmsInventoryRow(source, loadRows);
    }

    private String key(String name, String color, String specs) {
        return name + "\u0001" + color + "\u0001" + specs;
    }

    private Map<String, Object> request(String url, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);
        Map<String, Object> body = response.getBody();
        if (body == null || number(body.get("code")) != 0) {
            throw new IllegalStateException("OMS 接口调用失败：" + (body == null ? "无响应" : text(body.get("msg"))));
        }
        return body;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> rows(Map<String, Object> body) {
        Object data = body.get("data");
        if (!(data instanceof Map)) return Collections.emptyList();
        Object list = ((Map<?, ?>) data).get("list");
        if (!(list instanceof List)) return Collections.emptyList();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object row : (List<?>) list) if (row instanceof Map) result.add((Map<String, Object>) row);
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> rowsFlexible(Map<String, Object> body) {
        Object data = body.get("data");
        if (data instanceof List) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (Object row : (List<?>) data) if (row instanceof Map) result.add((Map<String, Object>) row);
            return result;
        }
        return rows(body);
    }

    private BigDecimal sum(Map<String, Object> row, String... keys) {
        BigDecimal total = BigDecimal.ZERO;
        for (String key : keys) {
            BigDecimal value = decimal(row.get(key));
            if (value != null) total = total.add(value);
        }
        return total;
    }

    private Map<String, Object> result(Long id, boolean existing, int detailCount) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sourceOrderId", id);
        result.put("alreadyBuilt", existing);
        result.put("detailCount", detailCount);
        return result;
    }

    private BigDecimal decimal(Object value) {
        if (value == null || text(value).isEmpty()) return null;
        try { return new BigDecimal(text(value)); } catch (NumberFormatException e) { return null; }
    }

    private String decimalText(Object value) {
        BigDecimal number = decimal(value);
        return number == null ? text(value) : number.stripTrailingZeros().toPlainString();
    }

    private int number(Object value) {
        try { return Integer.parseInt(text(value)); } catch (NumberFormatException e) { return -1; }
    }

    private String formatDateTime(Object value) {
        if (value == null) return "";
        String text = String.valueOf(value).trim().replace('T', ' ');
        return text.length() > 19 ? text.substring(0, 19) : text;
    }

    private String text(Object value) { return value == null ? "" : String.valueOf(value).trim(); }
}
