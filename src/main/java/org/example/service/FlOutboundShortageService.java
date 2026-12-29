package org.example.service;

import org.example.DTO.OutboundAccessoryWebhookItem;
import org.example.repository.AccessoriesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 出库单详情页缺料推送流程。
 * PDA短拣报缺不属于此流程，不应修改生产单的特殊情况。
 */
@Service
public class FlOutboundShortageService {
    private final FlOutboundSelectionWebhookService webhookService;
    private final AccessoriesRepository accessoriesRepository;

    public FlOutboundShortageService(
            FlOutboundSelectionWebhookService webhookService,
            AccessoriesRepository accessoriesRepository) {
        this.webhookService = webhookService;
        this.accessoriesRepository = accessoriesRepository;
    }

    @Transactional
    public void submit(List<OutboundAccessoryWebhookItem> items) {
        List<Integer> sourceOrderIds = resolveUniqueActiveSourceOrderIds(items);

        // 只有外部缺料请求发送成功后，才将生产单标记为缺料。
        webhookService.send(items);

        for (Integer sourceOrderId : sourceOrderIds) {
            if (accessoriesRepository.markSourceOrderShortage(sourceOrderId) != 1) {
                throw new IllegalStateException("缺料推送成功，但生产单特殊情况更新失败，请人工核对");
            }
        }
    }

    private List<Integer> resolveUniqueActiveSourceOrderIds(List<OutboundAccessoryWebhookItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("请至少选择一条辅料");
        }

        Set<String> sourceNos = new LinkedHashSet<>();
        for (OutboundAccessoryWebhookItem item : items) {
            String sourceNo = item == null || item.getSourceNo() == null
                    ? "" : item.getSourceNo().trim();
            if (sourceNo.isEmpty()) {
                throw new IllegalArgumentException("生产单号不能为空");
            }
            sourceNos.add(sourceNo);
        }

        List<Integer> sourceOrderIds = new ArrayList<>();
        for (String sourceNo : sourceNos) {
            List<Integer> matches = accessoriesRepository.findActiveSourceOrderIds(sourceNo);
            if (matches.isEmpty()) {
                throw new IllegalArgumentException("未找到有效生产单：" + sourceNo);
            }
            if (matches.size() != 1) {
                throw new IllegalStateException("生产单号匹配到多条有效记录，请人工核对：" + sourceNo);
            }
            sourceOrderIds.add(matches.get(0));
        }
        return sourceOrderIds;
    }
}
