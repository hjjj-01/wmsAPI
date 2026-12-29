package org.example.model;

public class Fabric {
    private String fabricName;
    private String fabricAllName;
    private String fabricId;
    private String fabricCode;
    private String fabricColor;
    private String fabricSpec;
    private String fabricWeight;
    /** 基础数据列表分页参数。 */
    private Integer pageSize;
    private Integer pageNum;
    /** 是否存在有效的跺脚架关联（fabric_box_table.complete=1）。 */
    private Boolean hasFabricBox;
    private String stocktakeNumber;
    private String stocktakeTime;

    public String getStocktakeNumber() { return stocktakeNumber; }
    public void setStocktakeNumber(String stocktakeNumber) { this.stocktakeNumber = stocktakeNumber; }
    public String getStocktakeTime() { return stocktakeTime; }
    public void setStocktakeTime(String stocktakeTime) { this.stocktakeTime = stocktakeTime; }
    /** 生产日期，对应 fabric_table.instock_time。 */
    private String instockTime;

    public String getInstockTime() { return instockTime; }
    public void setInstockTime(String instockTime) { this.instockTime = instockTime; }
    private String vatNo;
    private String fabricWidth;
    private String createTime;
    private String outTime;
    private String fabricBoxCode;
    private Integer fabricNumber;
    private String storageCode;
    private String createOperator;
    private String outOperator;
    private Integer complete;
    private String fabricUnit;
    /** 上架流水中的原库位。历史流水可能为空。 */
    private String oldStorageCode;
    /** 上架流水中的新库位。面料上架阶段对应跺脚架编码。 */
    private String newStorageCode;
    /** 本次数值相对上次数值的变化量，仅用于流水记录。 */
    private String fabricWeightDiff;

    public String getOutTime() {
        return outTime;
    }

    public void setOutTime(String outTime) {
        this.outTime = outTime;
    }

    public String getOutOperator() {
        return outOperator;
    }

    public void setOutOperator(String outOperator) {
        this.outOperator = outOperator;
    }

    public String getFabricUnit() {
        return fabricUnit;
    }

    public void setFabricUnit(String fabricUnit) {
        this.fabricUnit = fabricUnit;
    }

    public String getOldStorageCode() {
        return oldStorageCode;
    }

    public void setOldStorageCode(String oldStorageCode) {
        this.oldStorageCode = oldStorageCode;
    }

    public String getNewStorageCode() {
        return newStorageCode;
    }

    public void setNewStorageCode(String newStorageCode) {
        this.newStorageCode = newStorageCode;
    }

    public String getFabricWeightDiff() {
        return fabricWeightDiff;
    }

    public void setFabricWeightDiff(String fabricWeightDiff) {
        this.fabricWeightDiff = fabricWeightDiff;
    }

    public String getCreateOperator() {
        return createOperator;
    }

    public void setCreateOperator(String createOperator) {
        this.createOperator = createOperator;
    }

    public Integer getComplete() {
        return complete;
    }

    public void setComplete(Integer complete) {
        this.complete = complete;
    }

    public String getStorageCode() {
        return storageCode;
    }

    public void setStorageCode(String storageCode) {
        this.storageCode = storageCode;
    }

    public Integer getFabricNumber() {
        return fabricNumber;
    }

    public void setFabricNumber(Integer fabricNumber) {
        this.fabricNumber = fabricNumber;
    }

    public String getFabricBoxCode() {
        return fabricBoxCode;
    }

    public void setFabricBoxCode(String fabricBoxCode) {
        this.fabricBoxCode = fabricBoxCode;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getFabricWidth() {
        return fabricWidth;
    }

    public void setFabricWidth(String fabricWidth) {
        this.fabricWidth = fabricWidth;
    }

    public String getFabricName() {
        return fabricName;
    }

    public void setFabricName(String fabricName) {
        this.fabricName = fabricName;
    }

    public String getFabricAllName() {
        return fabricAllName;
    }

    public void setFabricAllName(String fabricAllName) {
        this.fabricAllName = fabricAllName;
    }

    public String getFabricId() {
        return fabricId;
    }

    public void setFabricId(String fabricId) {
        this.fabricId = fabricId;
    }

    public String getFabricCode() {
        return fabricCode;
    }

    public void setFabricCode(String fabricCode) {
        this.fabricCode = fabricCode;
    }

    public String getFabricColor() {
        return fabricColor;
    }

    public void setFabricColor(String fabricColor) {
        this.fabricColor = fabricColor;
    }

    public String getVatNo() {
        return vatNo;
    }

    public void setVatNo(String vatNo) {
        this.vatNo = vatNo;
    }

    public String getFabricSpec() {
        return fabricSpec;
    }

    public void setFabricSpec(String fabricSpec) {
        this.fabricSpec = fabricSpec;
    }

    public String getFabricWeight() {
        return fabricWeight;
    }

    public void setFabricWeight(String fabricWeight) {
        this.fabricWeight = fabricWeight;
    }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }
    public Integer getPageNum() { return pageNum; }
    public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }
    public Boolean getHasFabricBox() { return hasFabricBox; }
    public void setHasFabricBox(Boolean hasFabricBox) { this.hasFabricBox = hasFabricBox; }

    @Override
    public String toString() {
        return "Fabric{" +
                "fabricId='" + fabricId + '\'' +
                ", fabricCode='" + fabricCode + '\'' +
                ", fabricName='" + fabricName + '\'' +
                ", fabricAllName='" + fabricAllName + '\'' +
                ", fabricColor='" + fabricColor + '\'' +
                ", fabricSpec='" + fabricSpec + '\'' +
                ", fabricWeight='" + fabricWeight + '\'' +
                ", vatNo='" + vatNo + '\'' +
                ", fabricWidth='" + fabricWidth + '\'' +
                ", fabricNumber=" + fabricNumber +
                ", fabricUnit='" + fabricUnit + '\'' +
                ", oldStorageCode='" + oldStorageCode + '\'' +
                ", newStorageCode='" + newStorageCode + '\'' +
                ", fabricWeightDiff='" + fabricWeightDiff + '\'' +
                ", fabricBoxCode='" + fabricBoxCode + '\'' +
                ", storageCode='" + storageCode + '\'' +
                ", complete=" + complete +
                ", createOperator='" + createOperator + '\'' +
                '}';
    }
}
