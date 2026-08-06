package org.example.model;

import java.util.List;

public class TuningWave {
    private List<String> accessories;
    private String ticketNumber;
    private String createTime;
    private String Operator;
    private String boxCount;
    private Integer pageNum;
    private Integer pageSize;
    private String tuningWaveCode;

    public List<String> getAccessories() {
        return accessories;
    }

    public void setAccessories(List<String> accessories) {
        this.accessories = accessories;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getOperator() {
        return Operator;
    }

    public void setOperator(String operator) {
        Operator = operator;
    }

    public String getBoxCount() {
        return boxCount;
    }

    public void setBoxCount(String boxCount) {
        this.boxCount = boxCount;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public String getTuningWaveCode() {
        return tuningWaveCode;
    }

    public void setTuningWaveCode(String tuningWaveCode) {
        this.tuningWaveCode = tuningWaveCode;
    }

    @Override
    public String toString() {
        return "TuningWave{" +
                "tuningWaveCode='" + tuningWaveCode + '\'' +
                ", ticketNumber='" + ticketNumber + '\'' +
                ", accessories=" + accessories +
                ", boxCount='" + boxCount + '\'' +
                ", Operator='" + Operator + '\'' +
                ", pageNum=" + pageNum +
                ", pageSize=" + pageSize +
                '}';
    }
}
