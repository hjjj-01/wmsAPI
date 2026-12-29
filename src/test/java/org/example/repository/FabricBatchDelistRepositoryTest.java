package org.example.repository;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import static org.mockito.Mockito.*;

class FabricBatchDelistRepositoryTest {
    @Test
    void transferUpdatesOnlyExactActiveRackAndPreservesFabricValues() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        repository.transferSelectedFabricRack("F1", "R1", "R3");
        verify(jdbc).update("UPDATE fabric_box_table SET fabric_box_code = ? " +
                "WHERE fabric_code = ? AND fabric_box_code = ? AND complete = 1", "R3", "F1", "R1");
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void writesTypedFlowWithNullDestinationAndZeroDelta() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        org.example.model.Fabric flow = new org.example.model.Fabric();
        flow.setFabricCode("F1"); flow.setOldStorageCode("R1");
        flow.setFabricWeightDiff("0"); flow.setCreateOperator("张三");
        flow.setCreateTime("2026-11-17 10:00:00");
        repository.insertFabricFlow(flow, "delist");
        verify(jdbc).update("INSERT INTO fabric_flow_table " +
                "(fabric_code,old_storage_code,new_storage_code,operator_weight,create_operator,create_time,`type`) " +
                "VALUES (?,?,?,?,?,?,?)", "F1", "R1", null, "0", "张三", "2026-11-17 10:00:00", "delist");
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void updatesOnlyActiveAssociationForExactFabricAndRack() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        repository.lockActiveFabricRacks("F1");
        repository.delistSelectedFabricRack("F1", "R1");
        verify(jdbc).queryForList("SELECT fabric_box_code FROM fabric_box_table WHERE fabric_code = ? AND complete = 1 FOR UPDATE", String.class, "F1");
        verify(jdbc).update("UPDATE fabric_box_table SET complete = 0 WHERE fabric_code = ? AND fabric_box_code = ? AND complete = 1", "F1", "R1");
        verifyNoMoreInteractions(jdbc);
    }
}
