package org.example.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FlOrderStatusCalculatorTest {

    @Test
    void manualPartialShippingMarkerKeepsPartiallyShippedStatusWithoutShipOrder() {
        FlOrderStatusCalculator.Facts facts = new FlOrderStatusCalculator.Facts(
                3, 1, 1, 0, 0, 1, 0, 1, 1);

        assertEquals(FlOrderStatusCalculator.PARTIALLY_SHIPPED,
                FlOrderStatusCalculator.calculate(facts));
    }

    @Test
    void followsTheFullWarehouseLifecycle() {
        assertStatus(1, 3, 3, 0, 0, 0, 0, 0, 0);
        assertStatus(2, 3, 0, 2, 1, 2, 0, 0, 2);
        assertStatus(3, 3, 1, 2, 1, 1, 1, 0, 2);
        assertStatus(4, 3, 0, 2, 0, 0, 2, 0, 2);
        assertStatus(5, 3, 0, 2, 0, 0, 2, 1, 1);
        assertStatus(6, 3, 0, 2, 0, 0, 2, 2, 0);
    }

    @Test
    void createdButUnassignedPickingOrderKeepsParentWaiting() {
        assertStatus(1, 2, 0, 1, 0, 1, 0, 0, 1);
    }

    @Test
    void allOfflineOrderIsCompletedWithoutPickingOrShipping() {
        assertStatus(6, 2, 0, 0, 0, 0, 0, 0, 0);
    }

    @Test
    void partialShippingWinsEvenWhenSomeDetailsStillWaitForPicking() {
        assertStatus(5, 4, 2, 1, 0, 0, 1, 1, 0);
    }

    @Test
    void emptyOrderDoesNotBecomeCompleted() {
        assertStatus(1, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    @Test
    void rejectsNegativeFacts() {
        assertThrows(IllegalArgumentException.class,
                () -> facts(-1, 0, 0, 0, 0, 0, 0, 0));
    }

    private void assertStatus(int expected,
                              int positiveDetails,
                              int pendingDetails,
                              int activePicking,
                              int startedPicking,
                              int unfinishedPicking,
                              int completedPicking,
                              int shippedOrders,
                              int unshippedPicking) {
        assertEquals(expected, FlOrderStatusCalculator.calculate(facts(
                positiveDetails,
                pendingDetails,
                activePicking,
                startedPicking,
                unfinishedPicking,
                completedPicking,
                shippedOrders,
                unshippedPicking
        )));
    }

    private FlOrderStatusCalculator.Facts facts(int positiveDetails,
                                                 int pendingDetails,
                                                 int activePicking,
                                                 int startedPicking,
                                                 int unfinishedPicking,
                                                 int completedPicking,
                                                 int shippedOrders,
                                                 int unshippedPicking) {
        return new FlOrderStatusCalculator.Facts(
                positiveDetails,
                pendingDetails,
                activePicking,
                startedPicking,
                unfinishedPicking,
                completedPicking,
                shippedOrders,
                unshippedPicking
        );
    }
}
