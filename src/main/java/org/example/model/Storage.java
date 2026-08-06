package org.example.model;

public class Storage {
    private String storageCode;
    private String storageType;
    private String belongType;
    private String position;
    private String createTime;
    private String createOperator;
    private Integer complete;
    private Integer pageSize;
    private Integer pageNum;
    private Integer storageRecordId;

    public Integer getStorageRecordId() {
        return storageRecordId;
    }

    public void setStorageRecordId(Integer storageRecordId) {
        this.storageRecordId = storageRecordId;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public String getStorageCode() {
        return storageCode;
    }

    public void setStorageCode(String storageCode) {
        this.storageCode = storageCode;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType;
    }

    public String getBelongType() {
        return belongType;
    }

    public void setBelongType(String belongType) {
        this.belongType = belongType;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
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

    @Override
    public String toString() {
        return "Storage{" +
                "storageRecordId=" + storageRecordId +
                ", storageCode='" + storageCode + '\'' +
                ", storageType='" + storageType + '\'' +
                ", belongType='" + belongType + '\'' +
                ", position='" + position + '\'' +
                ", complete=" + complete +
                ", createOperator='" + createOperator + '\'' +
                ", pageNum=" + pageNum +
                ", pageSize=" + pageSize +
                '}';
    }
}
