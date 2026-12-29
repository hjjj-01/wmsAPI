package org.example.controller;

import org.example.repository.PudaRepository;
import org.example.service.PudaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import javax.sql.DataSource;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PudaBackOrdersTest {
    private static final String REQUEST = "[{\"companyName\":\"厂家甲\",\"createTime\":\"2026-12-07 09:00:00\","
            + "\"sku\":\"SKU-A\",\"skuNum\":2},{\"sku\":\"SKU-B\",\"skuNum\":3}]";
    private static final String ORDER_NO = "BACK-001";
    private static final String VERIFY_SQL = "update backorders_table set complete = '已复核' where backOrders = ?";

    private DataSource dataSource;
    private Connection connection;
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);

        PudaService service = new PudaService(new PudaRepository(new JdbcTemplate(dataSource)), null);
        ProxyFactory proxy = new ProxyFactory(service);
        proxy.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(dataSource),
                new AnnotationTransactionAttributeSource()));
        mvc = MockMvcBuilders.standaloneSetup(new PudaController((PudaService) proxy.getProxy(), null, null)).build();
    }

    @Test
    void commitsBothSkuRowsWithTheGeneratedOrderNumberAndLegacyResponse() throws Exception {
        CallableStatement procedure = stubOrderProcedure();
        PreparedStatement detail = stubDetailInsert();
        when(detail.executeUpdate()).thenReturn(1, 1);

        mvc.perform(post("/api/puda/commitOrders").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("提交成功"));

        verify(procedure).setString(1, "厂家甲");
        verify(procedure).setString(2, "2026-12-07 09:00:00");
        verify(procedure).registerOutParameter(3, Types.VARCHAR);
        verify(detail).setString(1, "SKU-A");
        verify(detail).setString(1, "SKU-B");
        verify(detail, times(2)).setString(3, ORDER_NO);
        verify(connection).commit();
        verify(connection, never()).rollback();
        verify(dataSource).getConnection();
    }

    @Test
    void rollsBackWhenTheSecondDetailInsertDoesNotWriteARow() throws Exception {
        stubOrderProcedure();
        PreparedStatement detail = stubDetailInsert();
        when(detail.executeUpdate()).thenReturn(1, 0);

        mvc.perform(post("/api/puda/commitOrders").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("提交失败1"));

        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    void returnsLegacyFieldsForTheTwoReviewStatuses() throws Exception {
        Statement query = mock(Statement.class);
        ResultSet rows = mock(ResultSet.class);
        when(connection.createStatement()).thenReturn(query);
        when(query.executeQuery(contains("complete in ('未复核', '已复核')"))).thenReturn(rows);
        when(rows.next()).thenReturn(true, false);
        when(rows.getString("backOrders")).thenReturn(ORDER_NO);
        when(rows.getString("createTime")).thenReturn("2026-12-07 09:00:00");
        when(rows.getString("companyName")).thenReturn("厂家甲");
        when(rows.getString("complete")).thenReturn("未复核");

        mvc.perform(get("/api/puda/getOrdersList"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data[0].backOrders").value(ORDER_NO))
                .andExpect(jsonPath("$.data[0].createTime").value("2026-12-07 09:00:00"))
                .andExpect(jsonPath("$.data[0].companyName").value("厂家甲"))
                .andExpect(jsonPath("$.data[0].complete").value("未复核"));
    }

    @Test
    void returnsLegacyDetailFieldsByBackOrderNumber() throws Exception {
        PreparedStatement query = mock(PreparedStatement.class);
        ResultSet row = mock(ResultSet.class);
        when(connection.prepareStatement(contains("from back_orders_list_view where backOrders = ?")))
                .thenReturn(query);
        when(query.executeQuery()).thenReturn(row);
        when(row.next()).thenReturn(true, false);
        when(row.getString("backOrders")).thenReturn(ORDER_NO);
        when(row.getString("sku")).thenReturn("SKU-A");
        when(row.getLong("skuNum")).thenReturn(2L);
        when(row.getString("companyName")).thenReturn("厂家甲");
        when(row.getString("companyId")).thenReturn("C-001");
        when(row.getString("companyShort")).thenReturn("甲");
        when(row.getString("companyShortEn")).thenReturn("JIA");
        mvc.perform(post("/api/puda/getOrderDetail").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"backOrders\":\"BACK-001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("查询成功"))
                .andExpect(jsonPath("$.data[0].backOrders").value(ORDER_NO))
                .andExpect(jsonPath("$.data[0].sku").value("SKU-A"))
                .andExpect(jsonPath("$.data[0].skuNum").value(2))
                .andExpect(jsonPath("$.data[0].companyName").value("厂家甲"))
                .andExpect(jsonPath("$.data[0].companyId").value("C-001"))
                .andExpect(jsonPath("$.data[0].companyShort").value("甲"))
                .andExpect(jsonPath("$.data[0].companyShortEn").value("JIA"));

        verify(query).setString(1, ORDER_NO);
    }

    @Test
    void returnsAnEmptyDetailListForAnUnknownBackOrderNumber() throws Exception {
        PreparedStatement query = mock(PreparedStatement.class);
        when(connection.prepareStatement(contains("from back_orders_list_view where backOrders = ?")))
                .thenReturn(query);
        when(query.executeQuery()).thenReturn(mock(ResultSet.class));

        mvc.perform(post("/api/puda/getOrderDetail").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"backOrders\":\"UNKNOWN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void verifiesAnExistingBackOrderWithTheLegacyResponse() throws Exception {
        PreparedStatement update = mock(PreparedStatement.class);
        when(connection.prepareStatement(VERIFY_SQL)).thenReturn(update);
        when(update.executeUpdate()).thenReturn(1);

        mvc.perform(post("/api/puda/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"backOrders\":\"BACK-001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("审核成功"));
        verify(update).setString(1, ORDER_NO);
        verify(update).executeUpdate();
    }

    @Test
    void reportsVerificationFailureWhenNoBackOrderRowWasUpdated() throws Exception {
        PreparedStatement update = mock(PreparedStatement.class);
        when(connection.prepareStatement(VERIFY_SQL)).thenReturn(update);
        when(update.executeUpdate()).thenReturn(0);

        mvc.perform(post("/api/puda/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"backOrders\":\"UNKNOWN\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("审核失败"));
    }

    private CallableStatement stubOrderProcedure() throws Exception {
        CallableStatement procedure = mock(CallableStatement.class);
        when(connection.prepareCall(contains("insert_auto_backorder_code"))).thenReturn(procedure);
        when(procedure.getString(3)).thenReturn(ORDER_NO);
        return procedure;
    }

    private PreparedStatement stubDetailInsert() throws Exception {
        PreparedStatement detail = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(detail);
        return detail;
    }
}
