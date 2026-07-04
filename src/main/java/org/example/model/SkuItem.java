package org.example.model;

public class SkuItem {
    private String sku;
    private Integer commitNum;
    public void setSku(String sku) {
        this.sku = sku;
    }
    public String getSku() {
        return sku;
    }
    public void setCommitNum(Integer commitNum) {
        this.commitNum = commitNum;
    }
    public Integer getCommitNum() {
        return commitNum;
    }
}

