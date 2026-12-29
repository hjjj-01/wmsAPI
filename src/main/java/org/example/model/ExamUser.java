package org.example.model;

public class ExamUser {
    private Integer id;
    /** 所属仓库：考生/考官必填；管理员为 null（全局账号）。 */
    private Integer warehouseId;
    private String name;
    private String code;
    private String type;
    private String password;
    private String identity;
    /** 部门：质检 / 打包 / 压包。考生按部门查看考试；为空表示不限部门。 */
    private String department;
    /** 考官剩余分数（10 分制；考生和管理员为 null） */
    private Integer examinerScore;
    private String createTime;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Integer warehouseId) { this.warehouseId = warehouseId; }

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

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Integer getExaminerScore() { return examinerScore; }
    public void setExaminerScore(Integer examinerScore) { this.examinerScore = examinerScore; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
