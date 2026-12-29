package org.example.service;

import org.example.DTO.OutboundAccessoryWebhookItem;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlOutboundShortageServiceTest {
    private FlOutboundSelectionWebhookService webhookService;
    private AccessoriesRepository repository;
    private FlOutboundShortageService service;

    @BeforeEach
    void setUp() {
        webhookService = mock(FlOutboundSelectionWebhookService.class);
        repository = mock(AccessoriesRepository.class);
        service = new FlOutboundShortageService(webhookService, repository);
    }

    @Test
    void marksSourceOrderOnlyAfterWebhookSucceeds() {
        List<OutboundAccessoryWebhookItem> items = Collections.singletonList(item("FX260930-0001"));
        when(repository.findActiveSourceOrderIds("FX260930-0001"))
                .thenReturn(Collections.singletonList(1001));
        when(repository.markSourceOrderShortage(1001)).thenReturn(1);

        service.submit(items);

        verify(webhookService).send(items);
        verify(repository).markSourceOrderShortage(1001);
    }

    @Test
    void doesNotMarkSourceOrderWhenWebhookFails() {
        List<OutboundAccessoryWebhookItem> items = Collections.singletonList(item("FX260930-0001"));
        when(repository.findActiveSourceOrderIds("FX260930-0001"))
                .thenReturn(Collections.singletonList(1001));
        doThrow(new IllegalStateException("Webhook发送失败"))
                .when(webhookService).send(items);

        assertThrows(IllegalStateException.class, () -> service.submit(items));

        verify(repository, never()).markSourceOrderShortage(1001);
    }

    @Test
    void rejectsAmbiguousActiveSourceOrderBeforeWebhook() {
        List<OutboundAccessoryWebhookItem> items = Collections.singletonList(item("FX260930-0001"));
        when(repository.findActiveSourceOrderIds("FX260930-0001"))
                .thenReturn(Arrays.asList(1001, 1002));

        assertThrows(IllegalStateException.class, () -> service.submit(items));

        verify(webhookService, never()).send(items);
        verify(repository, never()).markSourceOrderShortage(1001);
        verify(repository, never()).markSourceOrderShortage(1002);
    }

    private OutboundAccessoryWebhookItem item(String sourceNo) {
        OutboundAccessoryWebhookItem item = new OutboundAccessoryWebhookItem();
        item.setSourceNo(sourceNo);
        item.setTargetStyle("STYLE-A");
        item.setCount("100");
        item.setFlNames(Collections.singletonList("纽扣-黑色"));
        return item;
    }
}
