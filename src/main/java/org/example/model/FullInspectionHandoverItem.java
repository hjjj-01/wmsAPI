package org.example.model;

public class FullInspectionHandoverItem {
    private Integer id;
    private Integer handoverId;
    private String handoverNo;
    private String storageNo;
    private Integer pieceCount;
    private String styleNo;
    private String otherInfo;
    private Integer status;        // 0=未完成 1=已完成
    private String completeTime;
    private String completeOperator;
    private String createTime;
    private Integer deleted;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getHandoverId() { return handoverId; }
    public void setHandoverId(Integer handoverId) { this.handoverId = handoverId; }
    public String getHandoverNo() { return handoverNo; }
    public void setHandoverNo(String handoverNo) { this.handoverNo = handoverNo; }
    public String getStorageNo() { return storageNo; }
    public void setStorageNo(String storageNo) { this.storageNo = storageNo; }
    public Integer getPieceCount() { return pieceCount; }
    public void setPieceCount(Integer pieceCount) { this.pieceCount = pieceCount; }
    public String getStyleNo() { return styleNo; }
    public void setStyleNo(String styleNo) { this.styleNo = styleNo; }
    public String getOtherInfo() { return otherInfo; }
    public void setOtherInfo(String otherInfo) { this.otherInfo = otherInfo; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getCompleteTime() { return completeTime; }
    public void setCompleteTime(String completeTime) { this.completeTime = completeTime; }
    public String getCompleteOperator() { return completeOperator; }
    public void setCompleteOperator(String completeOperator) { this.completeOperator = completeOperator; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
