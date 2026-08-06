package org.example.model;

public class Fabric {
    private String fabricName;
    private String fabricAllName;
    private String fabricId;
    private String fabricCode;
    private String fabricColor;
    private String fabricSpec;
    private String fabricWeight;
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
                ", fabricBoxCode='" + fabricBoxCode + '\'' +
                ", storageCode='" + storageCode + '\'' +
                ", complete=" + complete +
                ", createOperator='" + createOperator + '\'' +
                '}';
    }
}
