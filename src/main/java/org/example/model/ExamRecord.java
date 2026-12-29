package org.example.model;

public class ExamRecord {
    private Integer id;
    /** 考试记录所属仓库。 */
    private Integer warehouseId;
    private Integer paperId;
    private String paperTitle;
    private Integer userId;
    private String userName;
    private String userCode;
    private Integer examinerId;
    private String examinerName;
    private Integer score;
    /** 理论题得分（满分按试卷理论题分值计算，通常为100分制）。 */
    private Integer theoryScore;
    /** 线下实操得分，后台手工录入。 */
    private Integer practicalScore;
    /** 理论40% + 实操60%的最终得分。 */
    private Integer finalScore;
    /** 问答题是否全部完成评分：0未完成，1已完成。 */
    private Integer essayGraded;
    private Integer passScore;
    /** 后台是否已下发该场考试的证书资格：0 未下发，1 已下发。 */
    private Integer certificateEligible;
    private String status;
    private String startTime;
    private String endTime;
    private Integer durationUsed;
    private String createTime;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Integer warehouseId) { this.warehouseId = warehouseId; }

    public Integer getPaperId() { return paperId; }
    public void setPaperId(Integer paperId) { this.paperId = paperId; }

    public String getPaperTitle() { return paperTitle; }
    public void setPaperTitle(String paperTitle) { this.paperTitle = paperTitle; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserCode() { return userCode; }
    public void setUserCode(String userCode) { this.userCode = userCode; }

    public Integer getExaminerId() { return examinerId; }
    public void setExaminerId(Integer examinerId) { this.examinerId = examinerId; }

    public String getExaminerName() { return examinerName; }
    public void setExaminerName(String examinerName) { this.examinerName = examinerName; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public Integer getTheoryScore() { return theoryScore; }
    public void setTheoryScore(Integer theoryScore) { this.theoryScore = theoryScore; }

    public Integer getPracticalScore() { return practicalScore; }
    public void setPracticalScore(Integer practicalScore) { this.practicalScore = practicalScore; }

    public Integer getFinalScore() { return finalScore; }
    public void setFinalScore(Integer finalScore) { this.finalScore = finalScore; }

    public Integer getEssayGraded() { return essayGraded; }
    public void setEssayGraded(Integer essayGraded) { this.essayGraded = essayGraded; }

    public Integer getPassScore() { return passScore; }
    public void setPassScore(Integer passScore) { this.passScore = passScore; }

    public Integer getCertificateEligible() { return certificateEligible; }
    public void setCertificateEligible(Integer certificateEligible) { this.certificateEligible = certificateEligible; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public Integer getDurationUsed() { return durationUsed; }
    public void setDurationUsed(Integer durationUsed) { this.durationUsed = durationUsed; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
