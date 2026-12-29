package org.example.service;

import org.example.model.Accessories;
import org.example.model.OriginOrder;
import org.example.repository.AccessoriesRepository;
import org.example.repository.SnapFastenerPickingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessoriesServiceOrderStatusTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
        ReflectionTestUtils.setField(service, "snapFastenerPickingRepository", mock(SnapFastenerPickingRepository.class));
    }

    @Test
    void assigningPickingOrderMovesParentToPicking() {
        OriginOrder picking = new OriginOrder();
        picking.setId(30);
        when(repository.assignPickingOrder(picking)).thenReturn(1);
        when(repository.selectSourceAndOutId(org.mockito.ArgumentMatchers.any(Accessories.class)))
                .thenReturn(Collections.singletonList(orderRef(10, 20)));
        when(repository.getOrderStatusFacts(20)).thenReturn(facts(3, 0, 1, 1, 1, 0, 0, 1));

        assertTrue(service.assignPickingOrder(picking));

        verify(repository).updateOrderStatus(10, 20, FlOrderStatusCalculator.PICKING);
    }

    @Test
    void finalDeliveryMovesParentToCompleted() {
        OriginOrder shipment = new OriginOrder();
        shipment.setShipCode("FH001");
        when(repository.delivery(shipment)).thenReturn(1);
        when(repository.selectSourceAndOutIdInShip(shipment))
                .thenReturn(Collections.singletonList(orderRef(10, 20)));
        when(repository.getOrderStatusFacts(20)).thenReturn(facts(3, 0, 2, 0, 0, 2, 2, 0));

        assertTrue(service.delivery(shipment));

        verify(repository).updateOrderStatus(10, 20, FlOrderStatusCalculator.COMPLETED);
        verify(repository).recordSourceCompleteShippingTimeFromShipOrder(10, "FH001");
        verify(repository, never()).recordSourcePartialShippingTimeFromShipOrder(
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void partialDeliveryRecordsFirstPartialShippingTimeOnly() {
        OriginOrder shipment = new OriginOrder();
        shipment.setShipCode("FH001");
        when(repository.delivery(shipment)).thenReturn(1);
        when(repository.selectSourceAndOutIdInShip(shipment))
                .thenReturn(Collections.singletonList(orderRef(10, 20)));
        when(repository.getOrderStatusFacts(20)).thenReturn(facts(3, 0, 2, 0, 0, 2, 1, 1));

        assertTrue(service.delivery(shipment));

        verify(repository).updateOrderStatus(10, 20, FlOrderStatusCalculator.PARTIALLY_SHIPPED);
        verify(repository).recordSourcePartialShippingTimeFromShipOrder(10, "FH001");
        verify(repository, never()).recordSourceCompleteShippingTimeFromShipOrder(
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void allOfflineDetailsCompleteTheOrder() {
        Accessories detail = new Accessories();
        detail.setId(99);
        when(repository.selectSourceAndOutIdsByDetailIds(Collections.singletonList(detail)))
                .thenReturn(Collections.singletonList(orderRef(10, 20)));
        when(repository.goOffline(Collections.singletonList(detail))).thenReturn(1);
        when(repository.getOrderStatusFacts(20)).thenReturn(facts(2, 0, 0, 0, 0, 0, 0, 0));

        assertTrue(service.goOffline(Collections.singletonList(detail)));

        verify(repository).updateOrderStatus(10, 20, FlOrderStatusCalculator.COMPLETED);
    }

    @Test
    void rejectedDeliveryDoesNotTouchParentStatus() {
        OriginOrder shipment = new OriginOrder();
        shipment.setShipCode("FH001");
        when(repository.delivery(shipment)).thenReturn(0);

        assertThrows(RuntimeException.class, () -> service.delivery(shipment));

        verify(repository, never()).updateOrderStatus(
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void dashboardShippingCompletesDocumentsAndMovesPendingDetailsOffline() {
        when(repository.lockActiveSourceOrderForShipping(10)).thenReturn(true);
        when(repository.markPendingOutboundDetailsOffline(10)).thenReturn(2);
        when(repository.completePickingOrdersForShipping(10)).thenReturn(1);
        when(repository.completeShipOrdersForShipping(10)).thenReturn(1);
        when(repository.completeOutboundOrdersForShipping(10)).thenReturn(1);
        when(repository.completeSourceOrderForShipping(10)).thenReturn(1);

        Map<String, Object> result = service.markOperationOrderShipped(10);

        assertEquals(2, result.get("offlineDetailCount"));
        assertEquals(1, result.get("pickingOrderCount"));
        assertEquals(1, result.get("shipOrderCount"));
        assertEquals(1, result.get("outboundOrderCount"));
        assertEquals(1, result.get("sourceOrderCount"));
    }

    @Test
    void dashboardShippingRejectsCompletedOrHiddenSourceOrder() {
        when(repository.lockActiveSourceOrderForShipping(10)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.markOperationOrderShipped(10));

        verify(repository, never()).markPendingOutboundDetailsOffline(10);
        verify(repository, never()).completeSourceOrderForShipping(10);
    }

    @Test
    void dashboardPartialShippingOnlyShipsCompletedPickingOrders() {
        when(repository.lockPartiallyPickedSourceOrderForShipping(10)).thenReturn(true);
        when(repository.countCompletedPickingOrders(10)).thenReturn(2);
        when(repository.markSourceOrderPartiallyShipped(10)).thenReturn(1);

        Map<String, Object> result = service.markOperationOrderPartiallyShipped(10);

        assertEquals(2, result.get("completedPickingOrderCount"));
        verify(repository).markSourceOrderPartiallyShipped(10);
        verify(repository, never()).markPendingOutboundDetailsOffline(10);
    }

    @Test
    void dashboardPartialShippingRejectsOrdersOutsidePartiallyPickedStatus() {
        when(repository.lockPartiallyPickedSourceOrderForShipping(10)).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.markOperationOrderPartiallyShipped(10));

        verify(repository, never()).countCompletedPickingOrders(10);
        verify(repository, never()).markSourceOrderPartiallyShipped(10);
    }

    @Test
    void shortageSolutionUpdatesTheUniqueMarkedSourceOrder() {
        when(repository.findShortageSourceOrderIds("FX260930-0001"))
                .thenReturn(Collections.singletonList(10));
        when(repository.updateSourceShortageSolution(
                10, "缺料（处理方案：改用替代辅料）")).thenReturn(1);

        String result = service.updateShortageSolution(" FX260930-0001 ", " 改用替代辅料 ");

        assertEquals("缺料（处理方案：改用替代辅料）", result);
        verify(repository).updateSourceShortageSolution(10, result);
    }

    @Test
    void shortageSolutionRejectsAmbiguousHistoricalOrders() {
        when(repository.findShortageSourceOrderIds("FX260930-0001"))
                .thenReturn(Arrays.asList(10, 11));

        assertThrows(IllegalStateException.class,
                () -> service.updateShortageSolution("FX260930-0001", "补发"));

        verify(repository, never()).updateSourceShortageSolution(
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyString());
    }

    private Accessories orderRef(int sourceId, int outboundId) {
        Accessories ref = new Accessories();
        ref.setFatherId(sourceId);
        ref.setMainId(outboundId);
        return ref;
    }

    private Map<String, Object> facts(int positiveDetails,
                                      int pendingDetails,
                                      int activePicking,
                                      int startedPicking,
                                      int unfinishedPicking,
                                      int completedPicking,
                                      int shippedOrders,
                                      int unshippedPicking) {
        Map<String, Object> values = new HashMap<>();
        values.put("positive_detail_count", positiveDetails);
        values.put("pending_detail_count", pendingDetails);
        values.put("active_picking_count", activePicking);
        values.put("started_picking_count", startedPicking);
        values.put("unfinished_picking_count", unfinishedPicking);
        values.put("completed_picking_count", completedPicking);
        values.put("shipped_order_count", shippedOrders);
        values.put("unshipped_picking_count", unshippedPicking);
        return values;
    }
}
