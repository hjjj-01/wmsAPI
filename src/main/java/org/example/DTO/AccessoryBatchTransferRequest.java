package org.example.DTO;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 将选中的辅料库位库存统一移动到目标库位。 */
public class AccessoryBatchTransferRequest {
    private String targetStorageCode;
    private List<Selection> selections = new ArrayList<>();

    public String getTargetStorageCode() { return targetStorageCode; }
    public void setTargetStorageCode(String targetStorageCode) { this.targetStorageCode = targetStorageCode; }
    public List<Selection> getSelections() { return selections; }
    public void setSelections(List<Selection> selections) { this.selections = selections; }

    public static class Selection {
        private String flCode;
        private String sourceStorageCode;
        private BigDecimal transferNumber;

        public String getFlCode() { return flCode; }
        public void setFlCode(String flCode) { this.flCode = flCode; }
        public String getSourceStorageCode() { return sourceStorageCode; }
        public void setSourceStorageCode(String sourceStorageCode) { this.sourceStorageCode = sourceStorageCode; }
        public BigDecimal getTransferNumber() { return transferNumber; }
        public void setTransferNumber(BigDecimal transferNumber) { this.transferNumber = transferNumber; }
    }
}
