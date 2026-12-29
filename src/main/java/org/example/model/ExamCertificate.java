package org.example.model;

/**
 * 通过考试生成的证书编码及其使用状态。
 * certificateScore 为证书剩余分数，初始为 10，由考官现场扣分。
 */
public class ExamCertificate {
    private Integer id;
    /** 证书所属仓库。 */
    private Integer warehouseId;
    private String certCode;
    private Integer userId;
    private String userName;
    private Integer paperId;
    private String paperTitle;
    private Integer status;
    private Integer certificateScore;
    private Integer usedToday;
    private String lastUsedTime;
    private String createTime;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Integer warehouseId) { this.warehouseId = warehouseId; }

    public String getCertCode() { return certCode; }
    public void setCertCode(String certCode) { this.certCode = certCode; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public Integer getPaperId() { return paperId; }
    public void setPaperId(Integer paperId) { this.paperId = paperId; }

    public String getPaperTitle() { return paperTitle; }
    public void setPaperTitle(String paperTitle) { this.paperTitle = paperTitle; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getCertificateScore() { return certificateScore; }
    public void setCertificateScore(Integer certificateScore) { this.certificateScore = certificateScore; }

    public Integer getUsedToday() { return usedToday; }
    public void setUsedToday(Integer usedToday) { this.usedToday = usedToday; }

    public String getLastUsedTime() { return lastUsedTime; }
    public void setLastUsedTime(String lastUsedTime) { this.lastUsedTime = lastUsedTime; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
