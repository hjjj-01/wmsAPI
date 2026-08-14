package org.example.timing.model;

public class TimingReport {
    private Integer id;
    private Integer projectId;
    private String employee;
    private String startTime;
    private String endTime;
    private Double hours;
    /** Piece quantity with unit, for example 20件 or 3箱. */
    private String pieceCount;
    private String remark;
    private String createTime;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getProjectId() { return projectId; }
    public void setProjectId(Integer projectId) { this.projectId = projectId; }
    public String getEmployee() { return employee; }
    public void setEmployee(String employee) { this.employee = employee; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public Double getHours() { return hours; }
    public void setHours(Double hours) { this.hours = hours; }
    public String getPieceCount() { return pieceCount; }
    public void setPieceCount(String pieceCount) { this.pieceCount = pieceCount; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
