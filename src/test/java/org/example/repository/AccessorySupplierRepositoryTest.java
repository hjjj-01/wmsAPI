package org.example.repository;

import org.example.DTO.AccessorySupplierCandidate;
import org.example.model.Accessories;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.ResultSet;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccessorySupplierRepositoryTest {
    @Test
    void addFlDetailPersistsSupplier() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories item = new Accessories();
        item.setFlCode("FL001");
        item.setFlName("纽扣");
        item.setFlColor("黑");
        item.setFlType("10mm");
        item.setSupplier("甲供应商");
        item.setFlUnit("个");
        when(jdbc.update(anyString(),
                eq("FL001"), eq("纽扣黑10mm"), eq("纽扣"), eq("10mm"),
                eq("黑"), eq("甲供应商"), eq("个"), eq(1))).thenReturn(1);

        assertEquals(1, repository.addFlDetail(item));
    }

    @Test
    void activeCandidateQueryLocksAndReturnsSupplier() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("fl_code")).thenReturn("FL001");
        when(rs.getString("fl_all_name")).thenReturn("纽扣黑10mm");
        when(rs.getString("supplier")).thenReturn("甲供应商");
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("supplier"));
            assertTrue(sql.contains("FOR UPDATE"));
            assertArrayEquals(new Object[]{"纽扣", "黑", "10mm"}, call.getArgument(1));
            RowMapper<AccessorySupplierCandidate> mapper = call.getArgument(2);
            return Collections.singletonList(mapper.mapRow(rs, 0));
        });

        List<AccessorySupplierCandidate> rows = repository.findActiveAccessorySupplierCandidates(
                "纽扣", "黑", "10mm", true);
        assertEquals("甲供应商", rows.get(0).getSupplier());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void inStoragePersistsAndReturnsBatch() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories item = new Accessories();
        item.setInStorageCode("RK001");
        item.setBatch("B01");
        when(jdbc.update("insert into fl_in_storage_table " +
                "(in_storage_code,batch,create_operator,create_time,complete) values (?,?,?,?,?)",
                "RK001", "B01", null, null, 1)).thenReturn(1);
        assertEquals(1, repository.insertInStorageCode(item));

        ResultSet rs = mock(ResultSet.class);
        when(rs.getInt("fl_in_storage_id")).thenReturn(7);
        when(rs.getString("in_storage_code")).thenReturn("RK001");
        when(rs.getString("batch")).thenReturn("B01");
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("h.batch"));
            RowMapper<Accessories> mapper = call.getArgument(2);
            return Collections.singletonList(mapper.mapRow(rs, 0));
        });
        Accessories query = new Accessories();
        query.setId(7);
        List<Accessories> details = repository.getStorageOrderDetail(query);
        assertEquals("B01", details.get(0).getBatch());
    }
}
