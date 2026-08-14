package org.example.timing.model;

public class TimingProject {
    private Integer id;
    private Integer parentId;
    private String name;
    /**
     * Roles allowed to use this project. Multiple roles are separated with
     * the Chinese semicolon (；).
     */
    private String position;
    private Integer level;
    private Integer deleted;
    private String positions;
    private String programClass;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getParentId() { return parentId; }
    public void setParentId(Integer parentId) { this.parentId = parentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public Integer getLevel() { return level; }
    public void setLevel(Integer level) { this.level = level; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public String getPositions() { return positions; }
    public void setPositions(String positions) { this.positions = positions; }
    public String getProgramClass() { return programClass; }
    public void setProgramClass(String programClass) { this.programClass = programClass; }
}
