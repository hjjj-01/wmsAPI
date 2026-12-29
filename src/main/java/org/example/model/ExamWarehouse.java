package org.example.model;

/** 考试系统仓库维度字典。题库共用，考试/账号/成绩/证书按仓库隔离。 */
public class ExamWarehouse {
    private Integer id;
    private String code;
    private String name;
    private Integer enabled;
    private Integer sort;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
}
