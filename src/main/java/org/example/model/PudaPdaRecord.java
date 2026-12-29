package org.example.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class PudaPdaRecord {
    private Integer id;
    private String pdaNo;
    private String operator;
    private String remark;
    private String dateTime;
    private String backTime;
    private String action;
    private String sark;

    @JsonIgnore
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getPdaNo() {
        return pdaNo;
    }

    public void setPdaNo(String pdaNo) {
        this.pdaNo = pdaNo;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getDateTime() {
        return dateTime;
    }

    public void setDateTime(String dateTime) {
        this.dateTime = dateTime;
    }

    public String getBackTime() {
        return backTime;
    }

    public void setBackTime(String backTime) {
        this.backTime = backTime;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getSark() {
        return sark;
    }

    public void setSark(String sark) {
        this.sark = sark;
    }
}
