package org.example.service;

/**
 * 辅料生产单/出库单状态计算器。
 *
 * <p>状态只由子单据事实计算，不依赖主单当前状态，因此可以安全重复执行。</p>
 */
public final class FlOrderStatusCalculator {
    public static final int DISABLED = 0;
    public static final int WAITING_FOR_PICKING = 1;
    public static final int PICKING = 2;
    public static final int PARTIALLY_PICKED = 3;
    public static final int FULLY_PICKED = 4;
    public static final int PARTIALLY_SHIPPED = 5;
    public static final int COMPLETED = 6;

    private FlOrderStatusCalculator() {
    }

    public static int calculate(Facts facts) {
        if (facts == null) {
            throw new IllegalArgumentException("状态统计不能为空");
        }

        boolean allOffline = facts.positiveDetailCount > 0
                && facts.pendingDetailCount == 0
                && facts.activePickingCount == 0;
        boolean allPickingShipped = facts.activePickingCount > 0
                && facts.pendingDetailCount == 0
                && facts.unfinishedPickingCount == 0
                && facts.unshippedPickingCount == 0;

        if (allOffline || allPickingShipped) {
            return COMPLETED;
        }
        if (facts.shippedOrderCount > 0 || facts.manualPartialShippingCount > 0) {
            return PARTIALLY_SHIPPED;
        }
        if (facts.activePickingCount > 0
                && facts.pendingDetailCount == 0
                && facts.unfinishedPickingCount == 0) {
            return FULLY_PICKED;
        }
        if (facts.completedPickingCount > 0) {
            return PARTIALLY_PICKED;
        }
        if (facts.startedPickingCount > 0) {
            return PICKING;
        }
        return WAITING_FOR_PICKING;
    }

    public static final class Facts {
        private final int positiveDetailCount;
        private final int pendingDetailCount;
        private final int activePickingCount;
        private final int startedPickingCount;
        private final int unfinishedPickingCount;
        private final int completedPickingCount;
        private final int shippedOrderCount;
        private final int manualPartialShippingCount;
        private final int unshippedPickingCount;

        public Facts(int positiveDetailCount,
                     int pendingDetailCount,
                     int activePickingCount,
                     int startedPickingCount,
                     int unfinishedPickingCount,
                     int completedPickingCount,
                     int shippedOrderCount,
                     int unshippedPickingCount) {
            this(positiveDetailCount, pendingDetailCount, activePickingCount, startedPickingCount,
                    unfinishedPickingCount, completedPickingCount, shippedOrderCount, 0,
                    unshippedPickingCount);
        }

        public Facts(int positiveDetailCount,
                     int pendingDetailCount,
                     int activePickingCount,
                     int startedPickingCount,
                     int unfinishedPickingCount,
                     int completedPickingCount,
                     int shippedOrderCount,
                     int manualPartialShippingCount,
                     int unshippedPickingCount) {
            this.positiveDetailCount = nonNegative(positiveDetailCount, "positiveDetailCount");
            this.pendingDetailCount = nonNegative(pendingDetailCount, "pendingDetailCount");
            this.activePickingCount = nonNegative(activePickingCount, "activePickingCount");
            this.startedPickingCount = nonNegative(startedPickingCount, "startedPickingCount");
            this.unfinishedPickingCount = nonNegative(unfinishedPickingCount, "unfinishedPickingCount");
            this.completedPickingCount = nonNegative(completedPickingCount, "completedPickingCount");
            this.shippedOrderCount = nonNegative(shippedOrderCount, "shippedOrderCount");
            this.manualPartialShippingCount = nonNegative(manualPartialShippingCount, "manualPartialShippingCount");
            this.unshippedPickingCount = nonNegative(unshippedPickingCount, "unshippedPickingCount");
        }

        private static int nonNegative(int value, String field) {
            if (value < 0) {
                throw new IllegalArgumentException(field + " 不能为负数");
            }
            return value;
        }
    }
}
