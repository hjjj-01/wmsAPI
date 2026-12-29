package org.example.service;

import org.example.DTO.AccessorySupplierCandidate;
import org.example.DTO.AccessorySupplierMatchItem;
import org.example.DTO.AccessorySupplierMatchRequest;
import org.example.DTO.AccessorySupplierMatchResult;
import org.example.model.Accessories;
import org.example.model.OriginOrder;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccessoriesSupplierFeatureTest {
    private AccessoriesRepository repository;
    private AccessoriesService service;

    @BeforeEach
    void setUp() {
        repository = mock(AccessoriesRepository.class);
        service = new AccessoriesService();
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void addRequiresSupplierAndRejectsExistingSupplierCombination() {
        Accessories request = accessory();
        request.setSupplier(null);

        assertThrows(IllegalArgumentException.class, () -> service.addFlDetail(request));
        verifyNoInteractions(repository);

        request.setSupplier(" 甲供应商 ");
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));

        IllegalArgumentException duplicate = assertThrows(IllegalArgumentException.class,
                () -> service.addFlDetail(request));
        assertTrue(duplicate.getMessage().contains("相同供应商"));
        verify(repository).findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true);
        verify(repository, never()).addFlDetail(any(Accessories.class));
    }

    @Test
    void addPersistsTrimmedSupplierWithGeneratedCode() {
        BatchNoService batchNoService = mock(BatchNoService.class);
        ReflectionTestUtils.setField(service, "batchNoService", batchNoService);
        when(batchNoService.flBatchNo()).thenReturn("0001");
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Collections.emptyList());
        when(repository.addFlDetail(any(Accessories.class))).thenReturn(1);

        Accessories request = accessory();
        assertTrue(service.addFlDetail(request));
        assertEquals("FL0001", request.getFlCode());
        verify(repository).addFlDetail(argThat(saved ->
                "FL0001".equals(saved.getFlCode()) && "甲供应商".equals(saved.getSupplier())));
    }

    @Test
    void addAllowsSameAccessoryWithDifferentSupplier() {
        BatchNoService batchNoService = mock(BatchNoService.class);
        ReflectionTestUtils.setField(service, "batchNoService", batchNoService);
        when(batchNoService.flBatchNo()).thenReturn("0002");
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));
        when(repository.addFlDetail(any(Accessories.class))).thenReturn(1);

        Accessories request = accessory();
        request.setSupplier("乙供应商");
        assertTrue(service.addFlDetail(request));
        verify(repository).addFlDetail(argThat(saved ->
                "FL0002".equals(saved.getFlCode()) && "乙供应商".equals(saved.getSupplier())));
    }

    @Test
    void updateRejectsOtherCodeUsingSameSupplierCombination() {
        Accessories request = accessory();
        request.setFlCode("FL002");
        request.setStandardUser("张三");
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));

        IllegalArgumentException duplicate = assertThrows(IllegalArgumentException.class,
                () -> service.updateFlBase(request));
        assertTrue(duplicate.getMessage().contains("FL001"));
        verify(repository).requireActiveAccessories(Collections.singletonList("FL002"));
        verify(repository, never()).updateFlBase(any(Accessories.class));
    }

    @Test
    void updateAllowsOtherCodeUsingDifferentSupplier() {
        Accessories request = accessory();
        request.setFlCode("FL002");
        request.setSupplier("乙供应商");
        request.setStandardUser("张三");
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));
        when(repository.updateFlBase(request)).thenReturn(1);

        assertTrue(service.updateFlBase(request));
        verify(repository).updateFlBase(request);
    }

    @Test
    void inboundBatchIsRequiredAndPersisted() {
        Accessories request = new Accessories();
        request.setInStorageCode("RK001");

        assertThrows(IllegalArgumentException.class, () -> service.addInStorageCode(request));
        verifyNoInteractions(repository);

        request.setBatch(" B20261229 ");
        when(repository.insertInStorageCode(request)).thenReturn(1);
        assertTrue(service.addInStorageCode(request));
        assertEquals("B20261229", request.getBatch());
    }

    @Test
    void candidatesReturnNoneUniqueAndMultipleStatuses() {
        assertEquals(AccessorySupplierMatchResult.NONE, candidates().getStatus());

        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", false))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));
        AccessorySupplierMatchResult unique = candidates();
        assertEquals(AccessorySupplierMatchResult.UNIQUE, unique.getStatus());
        assertEquals(1, unique.getCandidateCount());

        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", false))
                .thenReturn(Arrays.asList(
                        candidate("FL001", "纽扣黑10mm", "甲供应商"),
                        candidate("FL002", "纽扣黑10mm", "乙供应商")));
        AccessorySupplierMatchResult multiple = candidates();
        assertEquals(AccessorySupplierMatchResult.MULTIPLE, multiple.getStatus());
        assertEquals(Arrays.asList("FL001", "FL002"),
                Arrays.asList(multiple.getCandidates().get(0).getFlCode(),
                        multiple.getCandidates().get(1).getFlCode()));
    }

    @Test
    void batchCandidatesReturnAlignedResultsAndUniqueCode() {
        AccessorySupplierMatchItem first = item("纽扣", "黑", "10mm");
        AccessorySupplierMatchItem invalid = item(null, "黑", "10mm");
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", false))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));

        List<AccessorySupplierMatchResult> results = service.getSourceOrderMatchCandidates(
                Arrays.asList(first, invalid));
        assertEquals(AccessorySupplierMatchResult.UNIQUE, results.get(0).getStatus());
        assertEquals("FL001", results.get(0).getFlCode());
        assertEquals(AccessorySupplierMatchResult.NONE, results.get(1).getStatus());
    }

    @Test
    void sourceOrderResolvesUniqueCandidateBeforeInsert() {
        OriginOrder order = order();
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));
        when(repository.selectSourceOrder(order)).thenReturn(0);
        when(repository.insertSourceOrder(order)).thenReturn(10);
        when(repository.insertSourceOrderDetail(order, 10)).thenReturn(1);

        assertTrue(service.addSourceOrder(order));
        assertEquals("FL001", order.getAccessoriesList().get(0).getFlCode());
        verify(repository).insertSourceOrderDetail(order, 10);
    }

    @Test
    void sourceOrderRejectsMultipleMatchesWithoutFirstMatch() {
        OriginOrder order = order();
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Arrays.asList(
                        candidate("FL001", "纽扣黑10mm", "甲供应商"),
                        candidate("FL002", "纽扣黑10mm", "乙供应商")));

        IllegalArgumentException ambiguous = assertThrows(IllegalArgumentException.class,
                () -> service.addSourceOrder(order));
        assertTrue(ambiguous.getMessage().contains("多个供应商"));
        verify(repository, never()).selectSourceOrder(any(OriginOrder.class));
        verify(repository, never()).insertSourceOrder(any(OriginOrder.class));
        verify(repository, never()).insertSourceOrderDetail(any(OriginOrder.class), anyInt());
    }

    @Test
    void sourceOrderExplicitCodeMustMatchActiveComponents() {
        Accessories detail = accessory();
        detail.setFlCode("FLX");
        OriginOrder order = order(detail);
        when(repository.findActiveAccessorySupplierCandidates("纽扣", "黑", "10mm", true))
                .thenReturn(Collections.singletonList(candidate("FL001", "纽扣黑10mm", "甲供应商")));

        assertThrows(IllegalArgumentException.class, () -> service.addSourceOrder(order));
        verify(repository, never()).insertSourceOrder(any(OriginOrder.class));
        verify(repository, never()).insertSourceOrderDetail(any(OriginOrder.class), anyInt());

        detail.setId(9);
        when(repository.updateOriginDetail(detail, "FL001")).thenReturn(1);
        detail.setFlCode(" FL001 ");
        assertTrue(service.validateSourceOrder(detail));
        assertEquals("FL001", detail.getFlCode());
    }

    private Accessories accessory() {
        Accessories accessory = new Accessories();
        accessory.setFlName("纽扣");
        accessory.setFlColor("黑");
        accessory.setFlType("10mm");
        accessory.setFlUnit("个");
        accessory.setSupplier("甲供应商");
        return accessory;
    }

    private OriginOrder order() {
        return order(accessory());
    }

    private AccessorySupplierMatchItem item(String flName, String flColor, String flType) {
        AccessorySupplierMatchItem item = new AccessorySupplierMatchItem();
        item.setFlName(flName);
        item.setFlColor(flColor);
        item.setFlType(flType);
        return item;
    }

    private OriginOrder order(Accessories detail) {
        OriginOrder order = new OriginOrder();
        order.setSourceNo("FX260101-0001");
        order.setRemark("OMS");
        order.setCreateOperator("系统");
        order.setPlanOrderDate("2026-01-01");
        order.setAccessoriesList(Collections.singletonList(detail));
        return order;
    }

    private AccessorySupplierMatchResult candidates() {
        AccessorySupplierMatchRequest request = new AccessorySupplierMatchRequest();
        request.setFlName("纽扣");
        request.setFlColor("黑");
        request.setFlType("10mm");
        return service.getSourceOrderMatchCandidates(request);
    }

    private AccessorySupplierCandidate candidate(String code, String allName, String supplier) {
        return new AccessorySupplierCandidate(code, allName, supplier);
    }
}
