package org.example.controller;

import org.example.model.PudaBagName;
import org.example.repository.PudaRepository;
import org.example.service.PudaFeishuIdentityService;
import org.example.service.PudaMdmRegistrationService;
import org.example.service.PudaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.sql.ResultSet;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifies the legacy print client's JSON contract through controller, service and row mapping. */
class PudaBagGetNameTest {
    private JdbcTemplate jdbc;
    private StringRedisTemplate redis;
    private PudaFeishuIdentityService feishu;
    private PudaMdmRegistrationService mdm;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        jdbc = mock(JdbcTemplate.class);
        redis = mock(StringRedisTemplate.class);
        feishu = mock(PudaFeishuIdentityService.class);
        mdm = mock(PudaMdmRegistrationService.class);
        PudaService service = new PudaService(new PudaRepository(jdbc), redis);
        mvc = MockMvcBuilders.standaloneSetup(new PudaController(service, feishu, mdm)).build();
    }

    @Test
    @SuppressWarnings("unchecked")
    void returnsLegacyMessageArrayAndPreservesPersonCodeForPrinting() throws Exception {
        ResultSet row = mock(ResultSet.class);
        when(row.getString("person_name")).thenReturn("张三");
        when(row.getString("person")).thenReturn("PD001");
        when(jdbc.query(anyString(), any(RowMapper.class), eq("普达仓"))).thenAnswer(call -> {
            RowMapper<PudaBagName> mapper = call.getArgument(1);
            return Collections.singletonList(mapper.mapRow(row, 0));
        });

        mvc.perform(post("/api/puda/bagGetName").contentType(MediaType.APPLICATION_JSON)
                .content("{\"warehouse\":\"普达仓\",\"person\":\"ignored\",\"printNums\":1,\"spec\":\"28*32\",\"pdBagId\":9}"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"type\":\"success\",\"message\":[{\"personName\":\"张三\","
                        + "\"person\":\"PD001\",\"warehouse\":null,\"pdBagId\":null,\"printNums\":null,\"spec\":null}]}", true));

        verify(jdbc).query(contains("where warehouse = ?"), any(RowMapper.class), eq("普达仓"));
        verifyNoMoreInteractions(jdbc);
        verifyNoInteractions(redis, feishu, mdm);
    }

    @Test
    @SuppressWarnings("unchecked")
    void warehouseWithoutPersonnelReturnsSuccessfulEmptyList() throws Exception {
        when(jdbc.query(anyString(), any(RowMapper.class), eq("无人员仓库")))
                .thenReturn(Collections.emptyList());
        mvc.perform(post("/api/puda/bagGetName").contentType(MediaType.APPLICATION_JSON)
                .content("{\"warehouse\":\"无人员仓库\"}"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"type\":\"success\",\"message\":[]}", true));
        verify(jdbc).query(contains("where warehouse = ?"), any(RowMapper.class), eq("无人员仓库"));
        verifyNoMoreInteractions(jdbc);
        verifyNoInteractions(redis, feishu, mdm);
    }

    @Test
    @SuppressWarnings("unchecked")
    void databaseFailureKeepsLegacyErrorShapeWithoutExposingDatabaseDetails() throws Exception {
        when(jdbc.query(anyString(), any(RowMapper.class), eq("普达仓")))
                .thenThrow(new DataAccessResourceFailureException("private database connection details"));
        mvc.perform(post("/api/puda/bagGetName").contentType(MediaType.APPLICATION_JSON)
                .content("{\"warehouse\":\"普达仓\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"type\":\"danger\",\"message\":\"人员查询失败，请稍后重试\"}", true));
        verifyNoInteractions(redis, feishu, mdm);
    }
}
