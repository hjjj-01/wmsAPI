package org.example.service;

import org.example.DTO.FabricLocationStocktakeRequest;
import org.example.repository.FabricLocationStocktakeRepository;
import org.example.repository.FabricLocationStocktakeRepository.State;
import org.junit.jupiter.api.*;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricLocationStocktakeServiceTest {
    FabricLocationStocktakeRepository repo;
    FabricLocationStocktakeService service;
    PlatformTransactionManager tx;
    Map<String,Object> task;
    FabricLocationStocktakeRequest r;
    State state;

    static Map<String,Object> map(Object... pairs) {
        Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<pairs.length;i+=2)m.put(pairs[i].toString(),pairs[i+1]);return m;
    }
    @BeforeEach void setup() {
        repo=mock(FabricLocationStocktakeRepository.class);
        tx=mock(PlatformTransactionManager.class);
        when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        ProxyFactory p=new ProxyFactory(new FabricLocationStocktakeService(repo));
        p.addAdvice(new TransactionInterceptor(tx,new AnnotationTransactionAttributeSource()));
        service=(FabricLocationStocktakeService)p.getProxy();
        task=map("id",1L,"status","scanning","revision",2,"user_id",7,"box_code","R1");
        when(repo.task(eq(1L),anyBoolean())).thenReturn(task);
        when(repo.user("u7")).thenReturn(map("user_id",7,"user_name","u7","nick_name","张三"));
        when(repo.items(1L)).thenAnswer(a->new ArrayList<Map<String,Object>>());
        r=new FabricLocationStocktakeRequest();r.taskId=1L;r.revision=2;
        state=new State();state.known=true;state.signature="v1";state.box="R1";state.weight=new BigDecimal("10");
        when(repo.state(anyString())).thenReturn(state);
    }
    Map<String,Object> item(String code, boolean scanned, Object weight) {
        return map("fabric_code",code,"expected",1,"scanned",scanned,"known_code",1,"baseline_state","v1","measured_weight",weight);
    }
    void items(Map<String,Object>... items) {
        // result() removes internal snapshots from response maps; each repository read is a new DB result.
        when(repo.items(1L)).thenAnswer(a->{List<Map<String,Object>> list=new ArrayList<>();for(Map<String,Object> i:items)list.add(new LinkedHashMap<>(i));return list;});
    }
    @Test void batchDispatchDeduplicatesAndUsesAuthenticatedActor() {
        r.boxCodes=Arrays.asList(" R1 ","r1","R2");r.userId=8;
        when(repo.assignee(8)).thenReturn("李四");
        assertEquals(2,service.create(r,"u7"));
        verify(repo).create("R1",8,"李四","张三(u7)");verify(repo).create("R2",8,"李四","张三(u7)");
        verify(tx).commit(any());
    }
    @Test void importingLocationsDoesNotAssignAndPreservesDuplicates() {
        r.boxCodes=Arrays.asList(" R1 ","r1","R2");
        when(repo.importLocation("R1","张三(u7)")).thenReturn(true);
        when(repo.importLocation("R2","张三(u7)")).thenReturn(false);
        Map<String,Object> result=service.importLocations(r,"u7");
        assertEquals(1,result.get("added"));assertEquals(2,result.get("skipped"));
        verify(repo).importLocation("R1","张三(u7)");verify(repo).importLocation("R2","张三(u7)");
        verify(repo,never()).create(anyString(),anyInt(),anyString(),anyString());
        verify(repo,never()).assignee(any());verify(tx).commit(any());
    }
    @Test void invalidLocationRollsBackEntireImport() {
        r.boxCodes=Arrays.asList("R1","R2");
        when(repo.importLocation("R1","张三(u7)")).thenReturn(true);
        when(repo.importLocation("R2","张三(u7)")).thenThrow(new IllegalArgumentException("库位不存在"));
        assertThrows(IllegalArgumentException.class,()->service.importLocations(r,"u7"));
        verify(tx).rollback(any());verify(tx,never()).commit(any());
    }
    @Test void invalidImportSizeOrBlankCodeRejectedBeforeWrites() {
        r.boxCodes=Collections.nCopies(1001,"R1");
        assertThrows(IllegalArgumentException.class,()->service.importLocations(r,"u7"));
        r.boxCodes=Arrays.asList("R1"," ");
        assertThrows(IllegalArgumentException.class,()->service.importLocations(r,"u7"));
        verify(repo,never()).importLocation(anyString(),anyString());
    }
    @Test void assignmentFailureRollsBackAllSelectedLocations() {
        r.boxCodes=Arrays.asList("R1","R2");r.userId=8;when(repo.assignee(8)).thenReturn("李四");
        doThrow(new IllegalArgumentException("请先导入库位")).when(repo).create("R2",8,"李四","张三(u7)");
        assertThrows(IllegalArgumentException.class,()->service.create(r,"u7"));
        verify(tx).rollback(any());verify(tx,never()).commit(any());
    }
    @Test void startCapturesSnapshotOnlyOnFirstStart() {
        task.put("status","assigned");when(repo.boxCodes("R1")).thenReturn(Arrays.asList("F2","F1"));
        service.act("start",r,"u7");
        verify(repo).addItem(1,"F1",true,state);verify(repo).addItem(1,"F2",true,state);
        task.put("status","scanning");
        assertThrows(IllegalArgumentException.class,()->service.act("start",r,"u7"));
        verify(repo,times(2)).addItem(anyLong(),anyString(),eq(true),any());
    }
    @Test void anotherUserCannotMutateAssignedTask() {
        task.put("user_id",8);
        assertThrows(IllegalArgumentException.class,()->service.act("start",r,"u7"));
        verify(repo,never()).stage(anyLong(),anyString(),anyString());
    }
    @Test void stalePageCannotSubmitOrOverwriteDraft() {
        r.revision=1;
        assertThrows(IllegalArgumentException.class,()->service.act("scan",r,"u7"));
        verify(repo,never()).scan(anyLong(),anyString(),anyBoolean(),anyString());
    }
    @Test void scanRecordsExtraAndReportsOriginalLocation() {
        r.fabricCode="F3";state.box="R9";
        Map<String,Object> result=service.act("scan",r,"u7");
        verify(repo).addItem(1,"F3",false,state);verify(repo).scan(1,"F3",true,"张三(u7)");
        assertTrue(result.get("message").toString().contains("R9"));
        verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());
    }
    @Test void unknownCodeIsRecordedButCannotBeWeighed() {
        r.fabricCode="UNKNOWN";state.known=false;state.weight=null;state.box="";
        assertTrue(service.act("scan",r,"u7").get("message").toString().contains("编码不存在"));
        task.put("status","weighing");items(item("UNKNOWN",true,null));r.weight=BigDecimal.ONE;
        assertThrows(IllegalArgumentException.class,()->service.act("weigh",r,"u7"));
        verify(repo,never()).weigh(anyLong(),anyString(),any(),anyString());
    }
    @Test void previouslyExpectedMaterialMovedElsewhereIsAlsoExtra() {
        r.fabricCode="F1";state.box="R9";state.signature="v2";items(item("F1",false,null));
        service.act("scan",r,"u7");
        verify(repo).invalidate(1,"F1",state);verify(repo).scan(1,"F1",true,"张三(u7)");
    }
    @Test void missingNeedsExplicitConfirmationAndNeverZerosInventory() {
        items(item("F1",false,null));
        assertThrows(IllegalArgumentException.class,()->service.act("round2",r,"u7"));
        verify(repo,never()).confirmMissing(anyLong());
        r.confirmMissing=true;service.act("round2",r,"u7");
        verify(repo).confirmMissing(1);verify(repo).stage(1,"weighing","张三(u7)");
        verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());
    }
    @Test void weighingOnlySavesDraftIncludingZero() {
        task.put("status","weighing");items(item("F1",true,null));r.fabricCode="F1";r.weight=BigDecimal.ZERO;
        service.act("weigh",r,"u7");verify(repo).weigh(1,"F1",BigDecimal.ZERO,"张三(u7)");
        verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());
    }
    @Test void unscannedCannotBeWeighed() {
        task.put("status","weighing");items(item("F1",false,null));r.fabricCode="F1";r.weight=BigDecimal.ONE;
        assertThrows(IllegalArgumentException.class,()->service.act("weigh",r,"u7"));
        verify(repo,never()).weigh(anyLong(),anyString(),any(),anyString());
    }
    @Test void finishingCanSkipAllWeights() {
        task.put("status","weighing");items(item("F1",true,null));
        service.act("finish",r,"u7");verify(repo).stage(1,"completed","张三(u7)");
        verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());verify(tx).commit(any());
    }
    @Test void changesAtFinishInvalidateDraftAndCommitRecheckWithoutInventoryWrites() {
        task.put("status","weighing");items(item("F1",true,new BigDecimal("12")));state.signature="new-flow-even-if-weight-same";
        assertTrue(service.act("finish",r,"u7").get("message").toString().contains("未更新任何重量"));
        verify(repo).invalidate(1,"F1",state);verify(repo).stage(1,"scanning","张三(u7)");
        verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());verify(tx).commit(any());
    }
    @Test void newArrivalRequiresNewRoundOneVerification() {
        task.put("status","weighing");when(repo.boxCodes("R1")).thenReturn(Collections.singletonList("FNEW"));
        service.act("finish",r,"u7");verify(repo).addItem(1,"FNEW",true,state);verify(repo).invalidate(1,"FNEW",state);
        verify(repo,never()).stage(1,"completed","张三(u7)");
    }
    @Test void anyWriteFailureRollsBackWholeTaskAndDoesNotComplete() {
        task.put("status","weighing");items(item("F1",true,new BigDecimal("12")),item("F2",true,new BigDecimal("13")));
        doThrow(new IllegalStateException("flow failed")).when(repo).applyWeight(eq(1L),argThat(i->"F2".equals(i.get("fabric_code"))),any(),anyString());
        assertThrows(IllegalStateException.class,()->service.act("finish",r,"u7"));
        verify(tx).rollback(any());verify(tx,never()).commit(any());verify(repo,never()).stage(1,"completed","张三(u7)");
    }
    @Test void repeatFinishDoesNotWriteAgainEvenWithOldRevision() {
        task.put("status","completed");r.revision=1;
        service.act("finish",r,"u7");verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());verify(repo,never()).stage(anyLong(),anyString(),anyString());
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());
    }
    @Test void cancelRetainsHistoryAndNeverTouchesInventory() {
        service.act("cancel",r,"u7");verify(repo).stage(1,"cancelled","张三(u7)");verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());
        task.put("status","cancelled");assertThrows(IllegalArgumentException.class,()->service.act("scan",r,"u7"));
    }
    @Test void invalidWeightRejectedBeforeSaving() {
        for(String v:Arrays.asList("-1","1.0000001","100000000"))assertThrows(IllegalArgumentException.class,()->FabricLocationStocktakeService.validateWeight(new BigDecimal(v)));
        FabricLocationStocktakeService.validateWeight(new BigDecimal("0"));
        FabricLocationStocktakeService.validateWeight(new BigDecimal("10.123456"));
    }

    @Test void extraInOtherRackTransfersAtCompletionEvenWithoutWeighing() {
        task.put("status","weighing");
        state.box="R9";
        Map<String,Object> extra=item("F1",true,null);extra.put("is_extra",1);
        items(extra);
        assertTrue(service.act("finish",r,"u7").get("message").toString().contains("1 卷"));
        verify(repo).adjustLocation(1L,"F1",state,"R1","张三(u7)");
        verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());
        verify(repo).stage(1L,"completed","张三(u7)");
    }

    @Test void extraWithoutRackShelvesAndUsesNewRackForWeightFlow() {
        task.put("status","weighing");
        state.box="";
        State moved=new State();moved.known=true;moved.weight=state.weight;moved.box="R1";
        when(repo.state("F1")).thenReturn(state,state,moved);
        Map<String,Object> extra=item("F1",true,new BigDecimal("12"));extra.put("is_extra",1);
        items(extra);
        service.act("finish",r,"u7");
        verify(repo).adjustLocation(1L,"F1",state,"R1","张三(u7)");
        verify(repo).applyWeight(eq(1L),anyMap(),eq(moved),eq("张三(u7)"));
    }

    @Test void confirmedMissingDelistsOnlyWhenStillAtTaskRack() {
        task.put("status","weighing");
        Map<String,Object> missing=item("F1",false,null);missing.put("missing_confirmed",1);
        items(missing);
        service.act("finish",r,"u7");
        verify(repo).adjustLocation(1L,"F1",state,null,"张三(u7)");
        verify(repo,never()).applyWeight(anyLong(),anyMap(),any(),anyString());
    }

    @Test void missingAlreadyMovedElsewhereIsNotDelisted() {
        task.put("status","weighing");state.box="R9";
        Map<String,Object> missing=item("F1",false,null);missing.put("missing_confirmed",1);
        items(missing);
        service.act("finish",r,"u7");
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());
        verify(repo).noteLocationAdjustment(eq(1L),eq("F1"),contains("无需下架"));
    }

    @Test void extraAlreadyAtCorrectRackDoesNotProduceAutomaticMove() {
        task.put("status","weighing");
        Map<String,Object> extra=item("F1",true,null);extra.put("is_extra",1);items(extra);
        service.act("finish",r,"u7");
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());
        verify(repo).noteLocationAdjustment(eq(1L),eq("F1"),contains("无需调整"));
    }

    @Test void unconfirmedMissingCannotFinishAndCannotDelist() {
        task.put("status","weighing");items(item("F1",false,null));
        assertThrows(IllegalArgumentException.class,()->service.act("finish",r,"u7"));
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());
        verify(tx).rollback(any());
    }

    @Test void invalidExtraKeepsExceptionButDoesNotInventInventory() {
        task.put("status","weighing");state.known=false;state.box="";
        Map<String,Object> extra=item("F1",true,null);extra.put("is_extra",1);extra.put("known_code",0);
        items(extra);
        assertTrue(service.act("finish",r,"u7").get("message").toString().contains("需人工核实"));
        verify(repo,never()).adjustLocation(anyLong(),anyString(),any(),any(),anyString());
        verify(repo).noteLocationAdjustment(eq(1L),eq("F1"),contains("未自动上架"));
    }

    @Test void locationAdjustmentFailureRollsBackWholeTask() {
        task.put("status","weighing");state.box="R9";
        Map<String,Object> extra=item("F1",true,null);extra.put("is_extra",1);items(extra);
        doThrow(new IllegalStateException("flow failed")).when(repo).adjustLocation(1L,"F1",state,"R1","张三(u7)");
        assertThrows(IllegalStateException.class,()->service.act("finish",r,"u7"));
        verify(tx).rollback(any());verify(tx,never()).commit(any());
        verify(repo,never()).stage(1L,"completed","张三(u7)");
    }
}
