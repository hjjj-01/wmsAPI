package org.example.model;

public class ExamUser {
    private Integer id;
    private String name;
    private String code;
    private String type;
    private String password;
    private String identity;
    /** 考官剩余分数（10 分制；考生和管理员为 null） */
    private Integer examinerScore;
    private String createTime;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getIdentity() { return identity; }
    public void setIdentity(String identity) { this.identity = identity; }

    public Integer getExaminerScore() { return examinerScore; }
    public void setExaminerScore(Integer examinerScore) { this.examinerScore = examinerScore; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
