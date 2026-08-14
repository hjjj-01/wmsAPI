package org.example.timing.model;

/** A person who submits timing reports and the role(s) assigned to them. */
public class TimingSubmitter {
    private String name;
    private String position;
    /**
     * Group assigned to the submitter.  The database column is named
     * {@code group}, which is a SQL keyword, so repository SQL quotes it.
     */
    private String group;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }
}
