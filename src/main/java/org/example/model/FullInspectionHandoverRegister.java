package org.example.model;

public class FullInspectionHandoverRegister {
    private Integer id;
    private Integer handoverId;
    private String handoverNo;
    private String stage;          // before_repair / after_repair / taken_away
    private String location;
    private String photos;
    private String registerTime;
    private String operator;
    private String createTime;
    private Integer deleted;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getHandoverId() { return handoverId; }
    public void setHandoverId(Integer handoverId) { this.handoverId = handoverId; }
    public String getHandoverNo() { return handoverNo; }
    public void setHandoverNo(String handoverNo) { this.handoverNo = handoverNo; }
    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getPhotos() { return photos; }
    public void setPhotos(String photos) { this.photos = photos; }
    public String getRegisterTime() { return registerTime; }
    public void setRegisterTime(String registerTime) { this.registerTime = registerTime; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
