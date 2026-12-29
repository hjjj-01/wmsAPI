package org.example.service;

import org.example.repository.LasenyunOmsTodoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Manually verifies the audit state of an existing OMS production-order todo. */
@Service
public class LasenyunOmsTodoSyncService {
    private final RestTemplate restTemplate;
    private final LasenyunOmsAuthService authService;
    private final LasenyunOmsTodoRepository repository;
    private final String baseUrl;

    public LasenyunOmsTodoSyncService(
            RestTemplate restTemplate,
            LasenyunOmsAuthService authService,
            LasenyunOmsTodoRepository repository,
            @Value("${lasenyun.oms.base-url:https://www.lasenyun.com}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.authService = authService;
        this.repository = repository;
        this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
    }

    /** 重新向 OMS 核验单条待办对应生产单的面料/辅料审核状态。 */
    public Map<String, Object> verifyAudit(long todoId) {
        Map<String, Object> todo = repository.findById(todoId);
        if (todo == null) throw new IllegalArgumentException("待办记录不存在");
        String currentStatus = text(todo.get("todo_status"));
        if (!"WAIT_AUDIT".equals(currentStatus)) {
            throw new IllegalStateException("只有待审核订单可以核验审核状态");
        }
        String sourceNo = text(todo.get("production_order_no"));
        String style = text(todo.get("spu_name"));
        BigDecimal quantity = decimal(todo.get("quantity"));
        if (sourceNo.isEmpty() && style.isEmpty()) {
            throw new IllegalStateException("待办缺少生产单号和款号，无法核验");
        }

        Map<String, Object> order;
        try {
            String token = authService.getAccessToken();
            order = findProductionOrderForAudit(token, sourceNo, style, quantity);
        } catch (Exception e) {
            repository.updateAuditStatus(todoId,
                    text(todo.get("fabric_audit_status")),
                    text(todo.get("accessory_audit_status")),
                    "WAIT_AUDIT", "OMS审核核验失败：" + safeMessage(e));
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new IllegalStateException("OMS审核核验失败", e);
        }

        String fabric = text(order.get("fabricAuditStatus"));
        String accessory = text(order.get("accessoryAuditStatus"));
        String status = isApproved(order) ? "WAIT_BUILD" : "WAIT_AUDIT";
        repository.updateAuditStatus(todoId, fabric, accessory, status, text(order.get("syncError")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todoId", todoId);
        result.put("productionOrderNo", sourceNo);
        result.put("fabricAuditStatus", fabric);
        result.put("accessoryAuditStatus", accessory);
        result.put("todoStatus", status);
        return result;
    }

    private Map<String, Object> findProductionOrderForAudit(String token, String sourceNo,
                                                              String style, BigDecimal quantity) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String candidate : styleCandidates(style)) {
            rows = fetchProductionOrders(token, candidate);
            if (!rows.isEmpty()) break;
        }
        if (!sourceNo.isEmpty()) {
            for (Map<String, Object> row : rows) {
                if (sourceNo.equals(text(row.get("skuPoNo")))) {
                    return auditResult(row);
                }
            }
        }
        List<Map<String, Object>> exact = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            BigDecimal rowQuantity = decimal(row.get("purchaseSum"));
            if (quantity != null && rowQuantity != null && rowQuantity.compareTo(quantity) == 0) exact.add(row);
        }
        if (exact.isEmpty()) {
            throw new IllegalStateException("OMS 未找到对应生产单，无法核验审核状态");
        }
        return auditResult(exact.get(0));
    }

    private Map<String, Object> auditResult(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productionOrderNo", text(row.get("skuPoNo")));
        result.put("fabricAuditStatus", text(row.get("technologyStatusF")));
        result.put("accessoryAuditStatus", text(row.get("technologyStatusM")));
        return result;
    }

    private List<Map<String, Object>> fetchProductionOrders(String token, String style) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/admin-api/scm/sku-po/product/page")
                .queryParam("pageNo", 1).queryParam("pageSize", 50).queryParam("cutStatus", false)
                .queryParam("spuName", style).build().toUriString();
        Map<String, Object> body = request(url, token);
        if (number(body.get("code")) != 0) throw new IllegalStateException("生产单查询失败：" + text(body.get("msg")));
        Object data = body.get("data");
        if (!(data instanceof Map) || !(((Map<?, ?>) data).get("list") instanceof List)) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object row : (List<?>) ((Map<?, ?>) data).get("list")) {
            if (row instanceof Map) rows.add((Map<String, Object>) row);
        }
        return rows;
    }

    private Map<String, Object> request(String url, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);
        return response.getBody() == null ? Collections.emptyMap() : response.getBody();
    }

    private List<String> styleCandidates(String style) {
        String value = style.trim();
        List<String> candidates = new ArrayList<>();
        candidates.add(value);
        String[] parts = value.split("-");
        for (int i = 1; i < parts.length; i++) {
            String candidate = String.join("-", java.util.Arrays.copyOfRange(parts, i, parts.length));
            if (!candidate.isEmpty() && !candidates.contains(candidate)) candidates.add(candidate);
        }
        return candidates;
    }

    private boolean isApproved(Map<String, Object> order) {
        return "2".equals(text(order.get("fabricAuditStatus")))
                && "2".equals(text(order.get("accessoryAuditStatus")));
    }

    private BigDecimal decimal(Object value) {
        if (value == null || text(value).isEmpty()) return null;
        try { return new BigDecimal(text(value)); } catch (NumberFormatException e) { return null; }
    }

    private int number(Object value) {
        try { return Integer.parseInt(text(value)); } catch (NumberFormatException e) { return -1; }
    }

    private String text(Object value) { return value == null ? "" : String.valueOf(value).trim(); }

    private String safeMessage(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
