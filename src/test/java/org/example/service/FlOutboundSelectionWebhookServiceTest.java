package org.example.service;

import org.example.DTO.OutboundAccessoryWebhookItem;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FlOutboundSelectionWebhookServiceTest {
    private static final String WEBHOOK_URL = "https://example.test/outbound-accessories";

    @Test
    void sendsOneOrderWithFlattenedAccessoryNameCollection() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        FlOutboundSelectionWebhookService service =
                new FlOutboundSelectionWebhookService(restTemplate, WEBHOOK_URL);

        server.expect(requestTo(WEBHOOK_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("["
                        + "{\"sourceNo\":\"FX260929-0001\",\"targetStyle\":\"STYLE-A\","
                        + "\"count\":\"120\",\"flNames\":["
                        + "\"32T圆腰绳顺色铜包头-黑色-0.6\\\\*145cm\","
                        + "\"32T圆腰绳顺色铜包头-50+75D四面弹深灰-0.6\\\\*145cm\"]}"
                        + "]", true))
                .andRespond(withSuccess("ok", MediaType.TEXT_PLAIN));

        List<OutboundAccessoryWebhookItem> items = new ArrayList<>();
        items.add(item("FX260929-0001", "STYLE-A", "120",
                Arrays.asList(
                        "32T圆腰绳顺色铜包头-黑色-0.6\\*145cm",
                        "32T圆腰绳顺色铜包头-50+75D四面弹深灰-0.6\\*145cm")));

        service.send(items);

        server.verify();
    }

    @Test
    void rejectsEmptySelection() {
        FlOutboundSelectionWebhookService service =
                new FlOutboundSelectionWebhookService(new RestTemplate(), WEBHOOK_URL);

        assertThrows(IllegalArgumentException.class, () -> service.send(new ArrayList<>()));
    }

    @Test
    void rejectsMissingRequiredField() {
        FlOutboundSelectionWebhookService service =
                new FlOutboundSelectionWebhookService(new RestTemplate(), WEBHOOK_URL);
        List<OutboundAccessoryWebhookItem> items = new ArrayList<>();
        items.add(item("FX260929-0001", "STYLE-A", "120", new ArrayList<>()));

        assertThrows(IllegalArgumentException.class, () -> service.send(items));
    }

    @Test
    void rejectsMissingWebhookConfiguration() {
        FlOutboundSelectionWebhookService service =
                new FlOutboundSelectionWebhookService(new RestTemplate(), " ");
        List<OutboundAccessoryWebhookItem> items = new ArrayList<>();
        items.add(item("FX260929-0001", "STYLE-A", "120", Arrays.asList("纽扣+黑色+10mm")));

        assertThrows(IllegalStateException.class, () -> service.send(items));
    }

    @Test
    void reportsNonSuccessWebhookResponseAsFailure() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        FlOutboundSelectionWebhookService service =
                new FlOutboundSelectionWebhookService(restTemplate, WEBHOOK_URL);

        server.expect(requestTo(WEBHOOK_URL))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        List<OutboundAccessoryWebhookItem> items = new ArrayList<>();
        items.add(item("FX260929-0001", "STYLE-A", "120", Arrays.asList("纽扣+黑色+10mm")));

        assertThrows(IllegalStateException.class, () -> service.send(items));
        server.verify();
    }

    private OutboundAccessoryWebhookItem item(
            String sourceNo, String targetStyle, String count, List<String> flNames) {
        OutboundAccessoryWebhookItem item = new OutboundAccessoryWebhookItem();
        item.setSourceNo(sourceNo);
        item.setTargetStyle(targetStyle);
        item.setCount(count);
        item.setFlNames(flNames);
        return item;
    }
}
