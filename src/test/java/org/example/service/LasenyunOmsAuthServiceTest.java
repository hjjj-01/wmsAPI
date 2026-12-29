package org.example.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class LasenyunOmsAuthServiceTest {

    @Test
    void loginSendsConfiguredPayloadAndCachesAccessToken() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        LasenyunOmsAuthService service = new LasenyunOmsAuthService(
                restTemplate,
                "https://www.lasenyun.com/",
                "tenant-a",
                "oms-user",
                "oms-password",
                false);

        server.expect(requestTo("https://www.lasenyun.com/admin-api/system/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.tenantName", equalTo("tenant-a")))
                .andExpect(jsonPath("$.username", equalTo("oms-user")))
                .andExpect(jsonPath("$.password", equalTo("oms-password")))
                .andExpect(jsonPath("$.rememberMe", equalTo(false)))
                .andRespond(withSuccess(
                        "{\"code\":0,\"data\":{\"userId\":\"u-1\",\"accessToken\":\"access-1\",\"refreshToken\":\"refresh-1\",\"expiresTime\":\"4102444800000\"},\"msg\":\"\"}",
                        MediaType.APPLICATION_JSON));

        Map<String, Object> result = service.login();

        assertEquals("u-1", result.get("userId"));
        assertEquals("access-1", result.get("accessToken"));
        assertEquals("refresh-1", result.get("refreshToken"));
        assertEquals(4102444800000L, result.get("expiresTime"));
        assertEquals("access-1", service.getAccessToken());
        server.verify();
    }

    @Test
    void missingBackendCredentialsAreRejectedBeforeRequest() {
        RestTemplate restTemplate = new RestTemplate();
        LasenyunOmsAuthService service = new LasenyunOmsAuthService(
                restTemplate,
                "https://www.lasenyun.com",
                "",
                "",
                "",
                false);

        assertThrows(IllegalStateException.class, service::login);
    }
}
