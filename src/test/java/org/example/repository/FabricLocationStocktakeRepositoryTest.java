package org.example.repository;

import org.example.repository.FabricLocationStocktakeRepository.State;
import org.example.model.Fabric;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricLocationStocktakeRepositoryTest {
    JdbcTemplate jdbc;
    AccessoriesRepository accessories;
    FabricLocationStocktakeRepository repo;
    Map<String,Object> item;
    State current;
    ResultSet rs;
    @BeforeEach @SuppressWarnings("unchecked") void setup() throws Exception {
        jdbc=mock(JdbcTemplate.class, call -> "update".equals(call.getMethod().getName()) ? 1 : RETURNS_DEFAULTS.answer(call));
        accessories=mock(AccessoriesRepository.class);
        repo=new FabricLocationStocktakeRepository(jdbc, accessories);
        item=new HashMap<>();item.put("fabric_code","F1");item.put("measured_weight",new BigDecimal("12.5"));
        current=new State();current.weight=new BigDecimal("10");current.box="R1";
        rs=mock(ResultSet.class);when(rs.getBigDecimal("fabric_weight")).thenReturn(new BigDecimal("12.5"));when(rs.getBigDecimal("stocktake_number")).thenReturn(new BigDecimal("12.5"));
        when(jdbc.query(anyString(),any(Object[].class),any(RowMapper.class))).thenAnswer(a->{RowMapper<BigDecimal> mapper=a.getArgument(2);return Collections.singletonList(mapper.mapRow(rs,0));});
        when(jdbc.queryForObject(anyString(),eq(BigDecimal.class),eq("F1"))).thenReturn(new BigDecimal("2.5"));
    }
    @Test void changedWeightWritesDifferenceWithSameLocationAndOperator() {
        repo.applyWeight(1,item,current,"张三(u7)");
        verify(jdbc).update("UPDATE fabric_table SET fabric_weight=?,stocktake_number=?,stocktake_time=NOW() WHERE fabric_code=? AND complete=1",
                new BigDecimal("12.5"),new BigDecimal("12.5"),"F1");
        verify(jdbc).update("INSERT INTO fabric_flow_table(fabric_code,old_storage_code,new_storage_code,operator_weight,create_operator,create_time,`type`) VALUES(?,?,?,?,?,NOW(),'stocktake')",
                "F1","R1","R1",new BigDecimal("2.5"),"张三(u7)");
        assertNoWrite("UPDATE fabric_box_table");
    }
    @Test void sameWeightStillSavesReferenceButNoFlow() {
        current.weight=new BigDecimal("12.50");repo.applyWeight(1,item,current,"张三(u7)");
        assertNoWrite("INSERT INTO fabric_flow_table");
        verify(jdbc).update(startsWith("UPDATE fabric_table"),eq(new BigDecimal("12.5")),eq(new BigDecimal("12.5")),eq("F1"));
    }
    @Test void missingOriginalLocationStaysNull() {
        current.box="";repo.applyWeight(1,item,current,"张三(u7)");
        verify(jdbc).update(startsWith("INSERT INTO fabric_flow_table"),eq("F1"),isNull(),isNull(),eq(new BigDecimal("2.5")),eq("张三(u7)"));
    }
    @Test void roundedInventoryOrReferenceCausesRollbackException() throws Exception {
        when(rs.getBigDecimal("fabric_weight")).thenReturn(new BigDecimal("13"));
        assertThrows(IllegalStateException.class,()->repo.applyWeight(1,item,current,"张三(u7)"));
        assertNoWrite("INSERT INTO fabric_flow_table");
        when(rs.getBigDecimal("fabric_weight")).thenReturn(new BigDecimal("12.5"));
        when(rs.getBigDecimal("stocktake_number")).thenReturn(new BigDecimal("13"));
        assertThrows(IllegalStateException.class,()->repo.applyWeight(1,item,current,"张三(u7)"));
    }
    @Test void roundedFlowDifferenceCausesRollbackException() {
        when(jdbc.queryForObject(anyString(),eq(BigDecimal.class),eq("F1"))).thenReturn(new BigDecimal("3"));
        assertTrue(assertThrows(IllegalStateException.class,()->repo.applyWeight(1,item,current,"张三(u7)")).getMessage().contains("流水差值字段精度不足"));
    }
    @Test void lowerMeasuredWeightWritesNegativeDifference() {
        current.weight=new BigDecimal("15");
        when(jdbc.queryForObject(anyString(),eq(BigDecimal.class),eq("F1"))).thenReturn(new BigDecimal("-2.5"));
        repo.applyWeight(1,item,current,"张三(u7)");
        verify(jdbc).update(startsWith("INSERT INTO fabric_flow_table"),eq("F1"),eq("R1"),eq("R1"),eq(new BigDecimal("-2.5")),eq("张三(u7)"));
    }
    @Test void unchangedValuesWithNewFlowProduceDifferentSnapshot() {
        when(jdbc.queryForList(contains("FROM fabric_flow_table"),eq(Long.class),eq("F1")))
                .thenReturn(Collections.singletonList(10L),Collections.singletonList(11L));
        assertNotEquals(repo.state("F1").signature,repo.state("F1").signature);
    }
    @Test void mysqlLocalDateTimeSnapshotIsStableAndDetectsTimeChanges() {
        java.time.LocalDateTime time=java.time.LocalDateTime.of(2026,11,26,19,21,0,123456000);
        Map<String,Object> fabric=new LinkedHashMap<>();
        fabric.put("fabric_id",1);fabric.put("complete",1);fabric.put("fabric_weight",new BigDecimal("12.50"));
        fabric.put("stocktake_time",time);
        Map<String,Object> box=new LinkedHashMap<>();
        box.put("fabric_box_code","DJ-01-01-01");box.put("complete",1);box.put("create_time",time);
        when(jdbc.queryForList(contains("FROM fabric_table WHERE"),eq("F1"))).thenReturn(Collections.singletonList(fabric));
        when(jdbc.queryForList(contains("FROM fabric_box_table WHERE"),eq("F1"))).thenReturn(Collections.singletonList(box));
        State first=repo.state("F1");
        assertTrue(first.known);assertEquals("DJ-01-01-01",first.box);
        assertEquals(first.signature,repo.state("F1").signature);
        fabric.put("stocktake_time",time.plusNanos(1000));
        assertNotEquals(first.signature,repo.state("F1").signature);
        fabric.put("stocktake_time",time);
        box.put("create_time",time.plusSeconds(1));
        assertNotEquals(first.signature,repo.state("F1").signature);
    }
    @Test void existingTimestampAndNullSnapshotsKeepTheirOriginalFormat() throws Exception {
        Map<String,Object> fabric=new LinkedHashMap<>();
        fabric.put("fabric_id",1);fabric.put("complete",1);fabric.put("fabric_weight",new BigDecimal("12.50"));
        fabric.put("stocktake_time",null);
        Map<String,Object> box=new LinkedHashMap<>();
        box.put("fabric_box_code","DJ-01-01-01");box.put("complete",1);
        box.put("create_time",java.sql.Timestamp.valueOf("2026-11-26 19:21:00"));
        List<Map<String,Object>> fabrics=Collections.singletonList(fabric),boxes=Collections.singletonList(box);
        when(jdbc.queryForList(contains("FROM fabric_table WHERE"),eq("F1"))).thenReturn(fabrics);
        when(jdbc.queryForList(contains("FROM fabric_box_table WHERE"),eq("F1"))).thenReturn(boxes);
        String original=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(Arrays.asList(fabrics,boxes,Collections.emptyList()));
        assertEquals(original,repo.state("F1").signature);
    }
    @Test void listFiltersTaskOwnerAndIncludesAllExceptionKinds() {
        org.example.DTO.FabricLocationStocktakeRequest request=new org.example.DTO.FabricLocationStocktakeRequest();
        request.mine=true;request.exception="any";request.pageNum=2;request.pageSize=20;
        when(jdbc.queryForObject(anyString(),any(Object[].class),eq(Long.class))).thenAnswer(call->{
            String sql=call.getArgument(0);
            assertTrue(sql.contains("t.user_id=?"));assertTrue(sql.contains("i.is_extra=1"));
            assertTrue(sql.contains("i.missing_confirmed=1"));assertTrue(sql.contains("i.known_code=0"));
            assertArrayEquals(new Object[]{7},call.getArgument(1));return 21L;
        });
        assertEquals(21L,repo.list(request,7).get("total"));
        verify(jdbc).queryForList(contains("has_invalid_code"),eq(7),eq(20),eq(20));
    }
    @Test void membershipAndSnapshotsUseCurrentLockingReads() {
        repo.boxCodes("R1");repo.state("F1");
        verify(jdbc).queryForList("SELECT fabric_code FROM fabric_box_table WHERE fabric_box_code=? AND complete=1 ORDER BY fabric_code FOR UPDATE",String.class,"R1");
        verify(jdbc).queryForList(contains("FROM fabric_table WHERE fabric_code=? ORDER BY fabric_id FOR UPDATE"),eq("F1"));
        verify(jdbc).queryForList(contains("FROM fabric_box_table WHERE fabric_code=? ORDER BY fabric_box_code,complete,create_time FOR UPDATE"),eq("F1"));
        verify(jdbc).queryForList(contains("ORDER BY fabric_flow_id DESC LIMIT 1 FOR UPDATE"),eq(Long.class),eq("F1"));
    }
    @Test void cannotAssignLocationBeforeItIsImported() {
        when(jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE","R1"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("storage_code","R1")));
        assertTrue(assertThrows(IllegalArgumentException.class,()->repo.create("R1",7,"张三","管理员")).getMessage().contains("先导入"));
        assertNoWrite("INSERT INTO fl_fabric_stocktake_task");
    }
    @Test void repeatedImportNeverReassignsOrResetsExistingProgress() {
        when(jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE","R1"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("storage_code","R1")));
        when(jdbc.queryForList("SELECT box_code FROM fl_fabric_stocktake_location WHERE box_code=? FOR UPDATE","R1"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("box_code","R1")));
        assertFalse(repo.importLocation("R1","管理员"));
        assertTrue(mockingDetails(jdbc).getInvocations().stream().noneMatch(call->"update".equals(call.getMethod().getName())));
    }
    @Test void importOnlyAddsRegistryWithoutAssigningUser() {
        when(jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE","R1"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("storage_code","R1")));
        assertTrue(repo.importLocation("R1","管理员"));
        verify(jdbc).update("INSERT INTO fl_fabric_stocktake_location(box_code,imported_by) VALUES(?,?)","R1","管理员");
        assertNoWrite("INSERT INTO fl_fabric_stocktake_task");
    }
    @Test void managementListIncludesUnassignedLocationsAndOnlyLatestRound() {
        org.example.DTO.FabricLocationStocktakeRequest request=new org.example.DTO.FabricLocationStocktakeRequest();
        request.status="pending";
        when(jdbc.queryForObject(anyString(),any(Object[].class),eq(Long.class))).thenAnswer(call->{
            String sql=call.getArgument(0);
            assertTrue(sql.contains("FROM fl_fabric_stocktake_location l LEFT JOIN"));
            assertTrue(sql.contains("SELECT MAX(h.id)"));
            assertTrue(sql.contains("t.id IS NULL OR t.status='cancelled' THEN 'pending'"));
            assertArrayEquals(new Object[]{"pending"},call.getArgument(1));return 2L;
        });
        assertEquals(2L,repo.list(request,7).get("total"));
        verify(jdbc).queryForList(contains("l.imported_by"),eq("pending"),eq(0),eq(20));
    }

    @Test void autoTransferMovesExactActiveRelationAndRecordsActualLocations() {
        current.known=true;
        when(jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE","R2"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("storage_code","R2")));
        when(accessories.transferSelectedFabricRack("F1","R1","R2")).thenReturn(1);
        when(accessories.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R2"));
        when(accessories.insertFabricFlow(any(Fabric.class),eq("transfer"))).thenReturn(1);
        repo.adjustLocation(1L,"F1",current,"R2","张三(u7)");
        verify(accessories).transferSelectedFabricRack("F1","R1","R2");
        verify(accessories).insertFabricFlow(argThat(f -> "F1".equals(f.getFabricCode()) &&
                "R1".equals(f.getOldStorageCode()) && "R2".equals(f.getNewStorageCode()) &&
                "0".equals(f.getFabricWeightDiff()) && "张三(u7)".equals(f.getCreateOperator())),eq("transfer"));
        verify(jdbc).update(startsWith("UPDATE fl_fabric_stocktake_item SET auto_location_action=?"),
                eq("transfer"),eq("R1"),eq("R2"),eq(1L),eq("F1"));
        assertNoWrite("UPDATE fabric_table");
    }

    @Test void autoDelistRemovesOnlyCurrentRackAndPreservesWeight() {
        when(accessories.delistSelectedFabricRack("F1","R1")).thenReturn(1);
        when(accessories.lockActiveFabricRacks("F1")).thenReturn(Collections.emptyList());
        when(accessories.insertFabricFlow(any(Fabric.class),eq("delist"))).thenReturn(1);
        repo.adjustLocation(1L,"F1",current,null,"张三(u7)");
        verify(accessories).insertFabricFlow(argThat(f -> "R1".equals(f.getOldStorageCode()) &&
                f.getNewStorageCode()==null && "0".equals(f.getFabricWeightDiff())),eq("delist"));
        verify(jdbc).update(startsWith("UPDATE fl_fabric_stocktake_item SET auto_location_action=?"),
                eq("delist"),eq("R1"),isNull(),eq(1L),eq("F1"));
        assertNoWrite("UPDATE fabric_table");
    }

    @Test void autoShelvingReusesInactiveRowOrInsertsNewRelation() {
        current.known=true;current.box="";
        when(jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE","R2"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("storage_code","R2")));
        when(accessories.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R2"));
        when(accessories.insertFabricFlow(any(Fabric.class),eq("shelving"))).thenReturn(1);
        repo.adjustLocation(1L,"F1",current,"R2","张三(u7)");
        verify(accessories,never()).insertFabricStorage(any());
        verify(jdbc).update(startsWith("UPDATE fabric_box_table SET fabric_box_code=?,complete=1"),eq("R2"),eq("F1"));
        when(jdbc.update(startsWith("UPDATE fabric_box_table SET fabric_box_code=?,complete=1"),eq("R2"),eq("F1"))).thenReturn(0);
        when(accessories.insertFabricStorage(any(Fabric.class))).thenReturn(1);
        repo.adjustLocation(2L,"F1",current,"R2","张三(u7)");
        verify(accessories).insertFabricStorage(argThat(f -> "F1".equals(f.getFabricCode()) && "R2".equals(f.getFabricBoxCode())));
        verify(jdbc).update(startsWith("UPDATE fl_fabric_stocktake_item SET auto_location_action=?"),
                eq("shelving"),isNull(),eq("R2"),eq(2L),eq("F1"));
        assertNoWrite("UPDATE fabric_table");
    }

    @Test void failedLocationFlowDoesNotMarkAdjustmentAsCompleted() {
        when(accessories.delistSelectedFabricRack("F1","R1")).thenReturn(1);
        when(accessories.lockActiveFabricRacks("F1")).thenReturn(Collections.emptyList());
        assertThrows(IllegalStateException.class,()->repo.adjustLocation(1L,"F1",current,null,"张三(u7)"));
        assertNoWrite("UPDATE fl_fabric_stocktake_item SET auto_location_action");
    }

    @Test void targetRackMustExistBeforeLocationChange() {
        current.known=true;
        assertThrows(IllegalArgumentException.class,()->repo.adjustLocation(1L,"F1",current,"INVALID","张三(u7)"));
        verifyNoInteractions(accessories);
    }
    void assertNoWrite(String sqlPrefix) {
        assertTrue(mockingDetails(jdbc).getInvocations().stream().noneMatch(call ->
                "update".equals(call.getMethod().getName()) && call.getArgument(0).toString().startsWith(sqlPrefix)));
    }
}
