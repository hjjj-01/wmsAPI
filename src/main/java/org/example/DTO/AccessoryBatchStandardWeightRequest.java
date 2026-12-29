package org.example.DTO;

import java.math.BigDecimal;
import java.util.List;

public class AccessoryBatchStandardWeightRequest {
    private List<Integer> ids;
    private BigDecimal standardWeight;
    private String standardUser;

    public List<Integer> getIds() { return ids; }
    public void setIds(List<Integer> ids) { this.ids = ids; }
    public BigDecimal getStandardWeight() { return standardWeight; }
    public void setStandardWeight(BigDecimal standardWeight) { this.standardWeight = standardWeight; }
    public String getStandardUser() { return standardUser; }
    public void setStandardUser(String standardUser) { this.standardUser = standardUser; }
}
