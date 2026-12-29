package org.example.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.PudaPdaRecord;
import org.example.repository.PudaRepository;
import org.example.service.PudaFeishuIdentityService;
import org.example.service.PudaMdmRegistrationService;
import org.example.service.PudaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Duration;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercises the HTTP -> registration -> MDM path without a database, Redis or real devices. */
class PudaRegistrationFlowTest {
    private static final String ENDPOINT = "http://127.0.0.1:8787/api/pda-registration";
    private static final String SERVER_TOKEN = "test-server-integration-token-123456789";
    private final ObjectMapper mapper = new ObjectMapper();
    private PudaRepository repository;
    private PudaFeishuIdentityService feishu;
    private StringRedisTemplate redis;
    private PlatformTransactionManager transactionManager;
    private TransactionStatus transaction;
    private PudaPdaRecord existing;
    private MockRestServiceServer mdm;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        repository = mock(PudaRepository.class);
        feishu = mock(PudaFeishuIdentityService.class);
        redis = mock(StringRedisTemplate.class);
        transactionManager = mock(PlatformTransactionManager.class);
        transaction = mock(TransactionStatus.class);
        when(transactionManager.getTransaction(any())).thenReturn(transaction);
        existing = record("空闲中");
        existing.setId(7);
        when(repository.findPda("123")).thenReturn(Collections.singletonList(existing));
        when(repository.borrowPda(any(), eq(7))).thenReturn(1);
        when(repository.returnPda(any(), same(existing))).thenReturn(1);
        when(repository.insertPdaOperation(same(existing), any())).thenReturn(1);
        configure(true);
    }

    private void configure(boolean enabled) {
        ProxyFactory proxy = new ProxyFactory(new PudaService(repository, redis));
        proxy.addAdvice(new TransactionInterceptor(transactionManager, new AnnotationTransactionAttributeSource()));
        PudaService service = (PudaService) proxy.getProxy();
        RestTemplateBuilder builder = new RestTemplateBuilder().additionalCustomizers(
                rest -> mdm = MockRestServiceServer.bindTo(rest).build());
        PudaMdmRegistrationService registration = new PudaMdmRegistrationService(
                service, redis, builder, mapper, enabled, ENDPOINT, SERVER_TOKEN);
        mvc = MockMvcBuilders.standaloneSetup(new PudaController(service, feishu, registration)).build();
    }

    @Test
    void manualConfigDoesNotRequireWarehouseCodeEvenWithMdmEnabled() throws Exception {
        mvc.perform(get("/api/puda/feishu/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.manualMdmAuthRequired").value(false));
    }

    @Test
    void manualBorrowWithoutAnyTokenSavesBeforeSendingMdmCommand() throws Exception {
        mdm.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + SERVER_TOKEN))
                .andExpect(content().json("{\"pdaNo\":\"123\",\"action\":\"已取走\",\"operator\":\"张三\"}"))
                .andExpect(request -> verify(repository).borrowPda(any(), eq(7)))
                .andExpect(request -> verify(transactionManager).commit(transaction))
                .andRespond(withSuccess("{\"commandId\":\"borrow-command\"}", MediaType.APPLICATION_JSON));

        mvc.perform(commit(record("已取走")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mdm.status").value("sent"))
                .andExpect(jsonPath("$.mdm.commandId").value("borrow-command"));
        verify(feishu, never()).requireName(any());
        verify(repository).insertPdaOperation(same(existing), argThat(r -> "已取走".equals(r.getAction())));
        mdm.verify();
    }

    @Test
    void manualReturnWithoutAnyTokenSavesBeforeSendingMdmCommand() throws Exception {
        existing.setAction("已取走");
        mdm.expect(requestTo(ENDPOINT))
                .andExpect(content().json("{\"pdaNo\":\"123\",\"action\":\"空闲中\",\"operator\":\"张三\"}"))
                .andExpect(request -> verify(repository).returnPda(any(), same(existing)))
                .andRespond(withSuccess("{\"commandId\":\"return-command\"}", MediaType.APPLICATION_JSON));

        mvc.perform(commit(record("空闲中")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mdm.status").value("sent"));
        verify(repository).insertPdaOperation(same(existing), argThat(r -> "空闲中".equals(r.getAction())));
        mdm.verify();
    }

    @Test
    void wrongStationDoesNotUpdateOrControlDevice() throws Exception {
        PudaPdaRecord request = record("已取走");
        request.setSark("xh");
        mvc.perform(commit(request)).andExpect(status().isBadRequest());
        verify(repository, never()).borrowPda(any(), any());
        mdm.verify();
    }

    @Test
    void missingNameAndInvalidActionDoNotUpdateOrControlDevice() throws Exception {
        PudaPdaRecord request = record("已取走");
        request.setOperator("");
        mvc.perform(commit(request)).andExpect(status().isBadRequest());
        mvc.perform(commit(record("unlock"))).andExpect(status().isBadRequest());
        verifyNoInteractions(repository);
        mdm.verify();
    }

    @Test
    void alreadyBorrowedDeviceDoesNotSendAnotherCommand() throws Exception {
        existing.setAction("已取走");
        mvc.perform(commit(record("已取走"))).andExpect(status().isBadRequest());
        verify(repository, never()).borrowPda(any(), any());
        mdm.verify();
    }

    @Test
    void failedDatabaseUpdateDoesNotSendCommand() throws Exception {
        when(repository.borrowPda(any(), eq(7))).thenReturn(0);
        mvc.perform(commit(record("已取走"))).andExpect(status().isBadRequest());
        verify(repository, never()).insertPdaOperation(any(), any());
        mdm.verify();
    }

    @Test
    void historyFailureRollsBackCurrentStateAndSkipsMdm() throws Exception {
        when(repository.insertPdaOperation(same(existing), any())).thenReturn(0);
        mvc.perform(commit(record("已取走"))).andExpect(status().isInternalServerError());

        verify(repository).borrowPda(any(), eq(7));
        verify(transactionManager).rollback(transaction);
        verify(transactionManager, never()).commit(any());
        mdm.verify();
    }

    @Test
    @SuppressWarnings("unchecked")
    void ringUsesSharedCooldownForTheCanonicalPdaNumberAndDoesNotRegister() throws Exception {
        ValueOperations<String, String> slots = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(slots);
        when(slots.setIfAbsent(eq("puda:mdm:ring:123"), anyString(), eq(Duration.ofMinutes(2))))
                .thenReturn(true, false);
        mdm.expect(requestTo(ENDPOINT)).andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + SERVER_TOKEN))
                .andExpect(content().json("{\"pdaNo\":\"123\",\"action\":\"ring\"}"))
                .andRespond(withSuccess("{\"commandId\":\"ring-command\"}", MediaType.APPLICATION_JSON));

        mvc.perform(ring("123", "rk")).andExpect(status().isOk())
                .andExpect(jsonPath("$.commandId").value("ring-command"));
        mvc.perform(ring("00123", "rk")).andExpect(status().isTooManyRequests());

        verify(repository, never()).insertPdaOperation(any(), any());
        mdm.verify();
    }

    @Test
    @SuppressWarnings("unchecked")
    void releasesRingCooldownAfterADefinitiveOfflineRejection() throws Exception {
        ValueOperations<String, String> slots = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(slots);
        when(slots.setIfAbsent(anyString(), anyString(), eq(Duration.ofMinutes(2)))).thenReturn(true);
        mdm.expect(requestTo(ENDPOINT)).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON).body("{\"message\":\"PDA离线\"}"));

        mvc.perform(ring("123", "rk")).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("PDA离线"));

        verify(redis).execute(any(RedisScript.class), eq(Collections.singletonList("puda:mdm:ring:123")), anyString());
        mdm.verify();
    }

    @Test
    void rejectsRingForAnotherChargingStation() throws Exception {
        mvc.perform(ring("123", "xh")).andExpect(status().isBadRequest());
        verifyNoInteractions(redis);
        mdm.verify();
    }

    private MockHttpServletRequestBuilder ring(String pdaNo, String station) {
        return post("/api/puda/pdaRing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pdaNo\":\"" + pdaNo + "\",\"sark\":\"" + station + "\"}");
    }

    @Test
    void databaseExceptionDoesNotSendCommand() throws Exception {
        when(repository.borrowPda(any(), eq(7)))
                .thenThrow(new DataAccessResourceFailureException("test database unavailable"));
        mvc.perform(commit(record("已取走"))).andExpect(status().isInternalServerError());
        mdm.verify();
    }

    @Test
    void offlineDeviceStillPreservesRegistrationAndReportsMdmFailure() throws Exception {
        mdm.expect(requestTo(ENDPOINT)).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON).body("{\"message\":\"PDA当前离线，未下发设备指令\"}"));
        mvc.perform(commit(record("已取走")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.mdm.status").value("failed"));
        verify(repository).borrowPda(any(), eq(7));
        mdm.verify();
    }

    @Test
    void connectionFailureReportsUnknownResultWithoutRepeatingRegistration() throws Exception {
        mdm.expect(requestTo(ENDPOINT)).andRespond(request -> { throw new IOException("test timeout"); });
        mvc.perform(commit(record("已取走")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mdm.status").value("failed"))
                .andExpect(jsonPath("$.mdm.message").value("MDM指令下发结果未知，请在MDM后台确认"));
        verify(repository, times(1)).borrowPda(any(), eq(7));
        mdm.verify();
    }

    @Test
    void disabledMdmPreservesOriginalRegistration() throws Exception {
        configure(false);
        mvc.perform(commit(record("已取走")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mdm").doesNotExist());
        verify(repository).borrowPda(any(), eq(7));
        mdm.verify();
    }

    @Test
    void reenabledFeishuRequiresIdentityBeforeRegistration() throws Exception {
        when(feishu.isEnabled()).thenReturn(true);
        when(feishu.requireName(null)).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请重新识别"));
        mvc.perform(commit(record("已取走"))).andExpect(status().isUnauthorized());
        verifyNoInteractions(repository);
        mdm.verify();
    }

    @Test
    void reenabledFeishuUsesVerifiedNameForRegistrationAndMdm() throws Exception {
        when(feishu.isEnabled()).thenReturn(true);
        when(feishu.requireName("feishu-session")).thenReturn("飞书姓名");
        mdm.expect(requestTo(ENDPOINT))
                .andExpect(content().json("{\"operator\":\"飞书姓名\"}"))
                .andRespond(withSuccess("{\"commandId\":\"feishu-command\"}", MediaType.APPLICATION_JSON));
        mvc.perform(commit(record("已取走")).header("X-Puda-Feishu-Token", "feishu-session"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mdm.status").value("sent"));
        verify(repository).borrowPda(argThat(r -> "飞书姓名".equals(r.getOperator())), eq(7));
        mdm.verify();
    }

    private MockHttpServletRequestBuilder commit(PudaPdaRecord record) throws Exception {
        return post("/api/puda/PdaCommit").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(record));
    }

    private PudaPdaRecord record(String action) {
        PudaPdaRecord record = new PudaPdaRecord();
        record.setPdaNo("123");
        record.setOperator("张三");
        record.setDateTime("2026-11-26 10:00:00");
        record.setSark("rk");
        record.setAction(action);
        return record;
    }
}
