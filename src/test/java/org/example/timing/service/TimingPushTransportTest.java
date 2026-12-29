package org.example.timing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import java.util.*;
import static org.example.timing.service.TimingPushCardBuilder.map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class TimingPushTransportTest {
    private MockRestServiceServer server;
    private TimingPushTransport transport;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final String BASE = "https://open.feishu.cn/open-apis";
    private static final String WEBHOOK = "https://test.feishu.cn/workflow-test";

    @BeforeEach void setup() {
        transport = new TimingPushTransport(new RestTemplateBuilder().additionalCustomizers(
                http -> server = MockRestServiceServer.bindTo(http).build()), mapper, WEBHOOK, "test-chat", BASE, "test-app", "test-secret");
    }

    @Test void sendsExactWebhookJsonAndChecksBusinessCode() {
        server.expect(requestTo(WEBHOOK)).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("[{\"employeeName\":\"张三\"}]", true))
                .andRespond(withSuccess("{\"code\":0}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(WEBHOOK)).andRespond(withSuccess("{\"code\":123,\"msg\":\"private\"}", MediaType.APPLICATION_JSON));
        transport.sendWebhook(Collections.singletonList(Collections.singletonMap("employeeName", "张三")));
        TimingPushTransport.DeliveryException error = assertThrows(TimingPushTransport.DeliveryException.class,
                () -> transport.sendWebhook(Collections.emptyList()));
        assertFalse(error.uncertain);
        assertFalse(error.getMessage().contains("private"));
        server.verify();
    }

    @Test void sendsInteractiveCardToConfiguredChatWithStableUuidAndCachedToken() {
        server.expect(requestTo(BASE + "/auth/v3/tenant_access_token/internal"))
                .andExpect(content().json("{\"app_id\":\"test-app\",\"app_secret\":\"test-secret\"}", true))
                .andRespond(withSuccess("{\"code\":0,\"tenant_access_token\":\"test-token\",\"expire\":7200}", MediaType.APPLICATION_JSON));
        Set<String> uuids = new HashSet<>();
        for (int i = 0; i < 2; i++) {
            server.expect(requestTo(BASE + "/im/v1/messages?receive_id_type=chat_id"))
                    .andExpect(header("Authorization", "Bearer test-token"))
                    .andExpect(request -> {
                        JsonNode body = mapper.readTree(((MockClientHttpRequest) request).getBodyAsString());
                        assertEquals("test-chat", body.path("receive_id").asText());
                        assertEquals("interactive", body.path("msg_type").asText());
                        assertEquals("orange", mapper.readTree(body.path("content").asText()).path("header").path("template").asText());
                        uuids.add(body.path("uuid").asText());
                    }).andRespond(withSuccess("{\"code\":0,\"data\":{\"message_id\":\"test-message\"}}", MediaType.APPLICATION_JSON));
        }
        assertEquals("test-message", transport.sendCard(map("header", map("template", "orange")), "same-request", 0));
        transport.sendCard(map("header", map("template", "orange")), "same-request", 0);
        assertEquals(1, uuids.size());
        server.verify();
    }
}
