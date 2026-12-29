package org.example.timing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class FeishuTimingAttendanceClientTest {
    private MockRestServiceServer server;
    private FeishuTimingAttendanceClient client;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final String BASE = "https://open.feishu.cn/open-apis";
    private static final String SCOPES = BASE + "/contact/v3/scopes?user_id_type=user_id&department_id_type=open_department_id&page_size=50";
    private static final String USERS = BASE + "/contact/v3/users/find_by_department?user_id_type=user_id&department_id_type=open_department_id&page_size=50&department_id=dept";
    private static final String TASKS = BASE + "/attendance/v1/user_tasks/query?employee_type=employee_id";
    private final LocalDate day = LocalDate.of(2026, 11, 14);

    @BeforeEach
    void setup() {
        client = new FeishuTimingAttendanceClient(new RestTemplateBuilder().additionalCustomizers(
                http -> server = MockRestServiceServer.bindTo(http).build()), BASE, "test-app", "test-secret");
    }

    private void token() {
        server.expect(requestTo(BASE + "/auth/v3/tenant_access_token/internal"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"code\":0,\"tenant_access_token\":\"test-token\",\"expire\":7200}", MediaType.APPLICATION_JSON));
    }

    private void ok(String url, String data) {
        server.expect(requestTo(url)).andExpect(header("Authorization", "Bearer test-token"))
                .andRespond(withSuccess("{\"code\":0,\"data\":" + data + "}", MediaType.APPLICATION_JSON));
    }

    @Test
    void pagesDirectoryDeduplicatesEmployeesAndBatchesOnlySubmittersThenCaches() throws Exception {
        token();
        ok(SCOPES, "{\"department_ids\":[\"dept\"],\"has_more\":true,\"page_token\":\"scope-next\"}");
        ok(SCOPES + "&page_token=scope-next", "{\"department_ids\":[\"dept\"]}");
        List<Map<String, String>> people = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < 51; i++) {
            Map<String, String> person = new LinkedHashMap<>();
            person.put("user_id", String.format("u%02d", i));
            person.put("name", "员工" + i);
            people.add(person);
            names.add("员工" + i);
        }
        ok(USERS, "{\"items\":" + mapper.writeValueAsString(people.subList(0, 50))
                + ",\"has_more\":true,\"page_token\":\"next\"}");
        List<Map<String, String>> last = new ArrayList<>(people.subList(49, 51));
        Map<String, String> outsider = new HashMap<>();
        outsider.put("user_id", "outside"); outsider.put("name", "非提交人"); last.add(outsider);
        ok(USERS + "&page_token=next", "{\"items\":" + mapper.writeValueAsString(last) + "}");
        Set<String> queried = new HashSet<>();
        for (int size : new int[]{50, 1}) {
            server.expect(requestTo(TASKS)).andExpect(method(HttpMethod.POST)).andExpect(request -> {
                JsonNode body = mapper.readTree(((MockClientHttpRequest) request).getBodyAsString());
                assertEquals(size, body.path("user_ids").size());
                assertEquals(20261114, body.path("check_date_from").asInt());
                assertEquals(20261114, body.path("check_date_to").asInt());
                for (JsonNode id : body.path("user_ids")) assertTrue(queried.add(id.asText()));
            }).andRespond(withSuccess("{\"code\":0,\"data\":{\"user_task_results\":[]}}", MediaType.APPLICATION_JSON));
        }
        FeishuTimingAttendanceClient.Snapshot result = client.query(day, names);
        assertEquals(51, result.employees.size());
        assertEquals(51, queried.size());
        assertFalse(queried.contains("outside"));
        assertTrue(result.unmatchedNames.isEmpty());
        assertSame(result, client.query(day, new HashSet<>(names)));
        server.verify();
    }

    @Test
    void retainsRecordIdOnlyPunchesHandlesSecondsAndMillisecondsAndDetectsSameNames() {
        token();
        ok(SCOPES, "{\"department_ids\":[\"dept\"]}");
        ok(USERS, "{\"items\":[{\"user_id\":\"a\",\"name\":\"张三\"},{\"user_id\":\"b\",\"name\":\"张三\"},{\"user_id\":\"c\",\"name\":\"李四\"}]}");
        ok(TASKS, "{\"user_task_results\":["
                + "{\"user_id\":\"a\",\"records\":[{\"check_in_record\":{\"record_id\":\"r1\",\"check_time\":\"1794614400\"},\"check_out_record\":{\"record_id\":\"r2\",\"check_time\":1794646800000}},"
                + "{\"check_in_record\":{\"record_id\":\"r1\",\"check_time\":\"1794614400\"}}]},"
                + "{\"employee_id\":\"b\",\"records\":[{\"check_in_record\":{\"record_id\":\"r3\"}}]},"
                + "{\"user_id\":\"c\",\"records\":[{\"check_in_record\":{\"record_id\":\"0\",\"check_time\":\"0\"}}]}]}");
        FeishuTimingAttendanceClient.Snapshot result = client.query(day, new HashSet<>(Arrays.asList("张三", "李四", "未匹配")));
        FeishuTimingAttendanceClient.Punches a = result.employees.get(0);
        assertTrue(a.present);
        assertEquals(2, a.punchCount());
        assertFalse(a.firstCheckTime.isEmpty());
        assertTrue(a.firstCheckTime.compareTo(a.lastCheckTime) < 0);
        assertTrue(a.ambiguousName);
        assertTrue(result.employees.get(1).present);
        assertEquals("", result.employees.get(1).firstCheckTime);
        assertFalse(result.employees.get(2).present);
        assertEquals(Collections.singletonList("未匹配"), result.unmatchedNames);
        server.verify();
    }

    @Test
    void businessFailureIsNotCachedOrReportedAsEmptyAttendance() {
        token();
        ok(SCOPES, "{\"department_ids\":[\"dept\"]}");
        ok(USERS, "{\"items\":[{\"user_id\":\"a\",\"name\":\"张三\"}]}");
        server.expect(requestTo(TASKS)).andRespond(withSuccess("{\"code\":99991672,\"msg\":\"private details\"}", MediaType.APPLICATION_JSON));
        ok(TASKS, "{\"user_task_results\":[]}");
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> client.query(day, Collections.singleton("张三")));
        assertTrue(error.getMessage().contains("99991672"));
        assertFalse(error.getMessage().contains("private details"));
        assertEquals(1, client.query(day, Collections.singleton("张三")).employees.size());
        server.verify();
    }

    @Test
    void supportsDirectUserScopesAndRejectsMismatchedAttendanceIds() {
        token();
        ok(SCOPES, "{\"user_ids\":[\"a\"]}");
        ok(BASE + "/contact/v3/users/a?user_id_type=user_id", "{\"user\":{\"user_id\":\"a\",\"name\":\"张三\"}}");
        ok(TASKS, "{\"user_task_results\":[{\"user_id\":\"unknown-open-id\"}]}");
        assertThrows(IllegalStateException.class, () -> client.query(day, Collections.singleton("张三")));
        server.verify();
    }
}
