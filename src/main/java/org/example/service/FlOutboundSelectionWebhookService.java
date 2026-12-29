package org.example.service;

import org.example.DTO.OutboundAccessoryWebhookItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class FlOutboundSelectionWebhookService {
    private static final Logger logger = LoggerFactory.getLogger(FlOutboundSelectionWebhookService.class);

    private final RestTemplate restTemplate;
    private final String webhookUrl;

    public FlOutboundSelectionWebhookService(
            RestTemplate restTemplate,
            @Value("${fl.outbound-selection.webhook:}") String webhookUrl) {
        this.restTemplate = restTemplate;
        this.webhookUrl = trim(webhookUrl);
    }

    public void send(List<OutboundAccessoryWebhookItem> items) {
        validate(items);
        if (webhookUrl.isEmpty()) {
            throw new IllegalStateException("出库单辅料Webhook未配置");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<List<OutboundAccessoryWebhookItem>> request = new HttpEntity<>(items, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(webhookUrl, request, String.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("Webhook发送失败，HTTP状态：" + response.getStatusCodeValue());
            }
            logger.info("出库单已选辅料Webhook发送成功，共{}条", items.size());
        } catch (RestClientResponseException e) {
            throw new IllegalStateException("Webhook发送失败，HTTP状态：" + e.getRawStatusCode(), e);
        } catch (RestClientException e) {
            throw new IllegalStateException("Webhook发送失败：无法连接目标地址", e);
        }
    }

    private void validate(List<OutboundAccessoryWebhookItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("请至少选择一条辅料");
        }
        for (int i = 0; i < items.size(); i++) {
            OutboundAccessoryWebhookItem item = items.get(i);
            int rowNumber = i + 1;
            if (item == null) {
                throw new IllegalArgumentException("第" + rowNumber + "条辅料数据不能为空");
            }
            requireText(item.getSourceNo(), rowNumber, "生产单号");
            requireText(item.getTargetStyle(), rowNumber, "款号");
            requireText(item.getCount(), rowNumber, "件数");
            requireAccessoryNames(item.getFlNames(), rowNumber);
        }
    }

    private void requireAccessoryNames(List<String> values, int rowNumber) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("第" + rowNumber + "条数据的辅料名称集合不能为空");
        }
        for (int i = 0; i < values.size(); i++) {
            if (trim(values.get(i)).isEmpty()) {
                throw new IllegalArgumentException("第" + rowNumber + "条数据的第" + (i + 1)
                        + "个辅料名称不能为空");
            }
        }
    }

    private void requireText(String value, int rowNumber, String fieldName) {
        if (trim(value).isEmpty()) {
            throw new IllegalArgumentException("第" + rowNumber + "条数据的" + fieldName + "不能为空");
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
