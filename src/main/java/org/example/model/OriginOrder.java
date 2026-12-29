package org.example.model;

import java.util.List;

public class OriginOrder {
    private Integer id;
    private Integer userId;
    private Integer fatherId;
    private Integer mainId;
    private String sourceNo;
    private String targetStyle;
    private String count;
    private String factory;
    private String remark;
    private String unexpectedSituation;
    private Integer isUrgent;
    private String createTime;
    private String createOperator;
    private String planOrderDate;
    /** 排单时间：OMS 排单消息的时间，自动建单时写入；合同签订时间(planOrderDate)为空时时效按它算。 */
    private String scheduleTime;
    /** 中台出库状态：0未确认 / 1已中台出库（文员在 OMS 完成库存发货后回本系统确认）。 */
    private Integer omsOutStatus;
    private String omsOutTime;
    private String omsOutOperator;
    private String partialShippingTime;
    private String completeShippingTime;
    private List<Accessories> accessoriesList;
    private Integer pageSize;
    private Integer pageNum;
    private Integer complete;
    private String outStorageCode;
    private String pickingNo;
    private String pickingOperator;
    private String startTime;
    private String endTime;
    private String pickTime;
    private Integer isCollect;
    private String storageCode;
    private String shipCode;
    private Integer pickId;
    private String logisticsCode;
    private String imageUrl;
    private Integer isOutNo;
    private List<Accessories> items;

    private String endTimeFirst;
    private String endTimeLast;

    public String getEndTimeFirst() {
        return endTimeFirst;
    }

    public void setEndTimeFirst(String endTimeFirst) {
        this.endTimeFirst = endTimeFirst;
    }

    public String getEndTimeLast() {
        return endTimeLast;
    }

    public void setEndTimeLast(String endTimeLast) {
        this.endTimeLast = endTimeLast;
    }

    public List<Accessories> getItems() {
        return items;
    }

    public void setItems(List<Accessories> items) {
        this.items = items;
    }

    public Integer getIsOutNo() {
        return isOutNo;
    }

    public void setIsOutNo(Integer isOutNo) {
        this.isOutNo = isOutNo;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getLogisticsCode() {
        return logisticsCode;
    }

    public void setLogisticsCode(String logisticsCode) {
        this.logisticsCode = logisticsCode;
    }

    public Integer getPickId() {
        return pickId;
    }

    public void setPickId(Integer pickId) {
        this.pickId = pickId;
    }

    public String getShipCode() {
        return shipCode;
    }

    public void setShipCode(String shipCode) {
        this.shipCode = shipCode;
    }

    public String getStorageCode() {
        return storageCode;
    }

    public void setStorageCode(String storageCode) {
        this.storageCode = storageCode;
    }

    public Integer getIsCollect() {
        return isCollect;
    }

    public void setIsCollect(Integer isCollect) {
        this.isCollect = isCollect;
    }

    public String getPickTime() {
        return pickTime;
    }

    public void setPickTime(String pickTime) {
        this.pickTime = pickTime;
    }

    public Integer getMainId() {
        return mainId;
    }

    public void setMainId(Integer mainId) {
        this.mainId = mainId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getPickingNo() {
        return pickingNo;
    }

    public void setPickingNo(String pickingNo) {
        this.pickingNo = pickingNo;
    }

    public String getPickingOperator() {
        return pickingOperator;
    }

    public void setPickingOperator(String pickingOperator) {
        this.pickingOperator = pickingOperator;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }



    public Integer getFatherId() {
        return fatherId;
    }

    public void setFatherId(Integer fatherId) {
        this.fatherId = fatherId;
    }

    public String getOutStorageCode() {
        return outStorageCode;
    }

    public void setOutStorageCode(String outStorageCode) {
        this.outStorageCode = outStorageCode;
    }

    public Integer getComplete() {
        return complete;
    }

    public void setComplete(Integer complete) {
        this.complete = complete;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getSourceNo() {
        return sourceNo;
    }

    public void setSourceNo(String sourceNo) {
        this.sourceNo = sourceNo;
    }

    public String getTargetStyle() {
        return targetStyle;
    }

    public void setTargetStyle(String targetStyle) {
        this.targetStyle = targetStyle;
    }

    public String getCount() {
        return count;
    }

    public void setCount(String count) {
        this.count = count;
    }

    public String getFactory() {
        return factory;
    }

    public void setFactory(String factory) {
        this.factory = factory;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getUnexpectedSituation() {
        return unexpectedSituation;
    }

    public void setUnexpectedSituation(String unexpectedSituation) {
        this.unexpectedSituation = unexpectedSituation;
    }

    public Integer getIsUrgent() {
        return isUrgent;
    }

    public void setIsUrgent(Integer isUrgent) {
        this.isUrgent = isUrgent;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getCreateOperator() {
        return createOperator;
    }

    public void setCreateOperator(String createOperator) {
        this.createOperator = createOperator;
    }

    public String getPlanOrderDate() {
        return planOrderDate;
    }

    public void setPlanOrderDate(String planOrderDate) {
        this.planOrderDate = planOrderDate;
    }

    public String getScheduleTime() {
        return scheduleTime;
    }

    public void setScheduleTime(String scheduleTime) {
        this.scheduleTime = scheduleTime;
    }

    public Integer getOmsOutStatus() {
        return omsOutStatus;
    }

    public void setOmsOutStatus(Integer omsOutStatus) {
        this.omsOutStatus = omsOutStatus;
    }

    public String getOmsOutTime() {
        return omsOutTime;
    }

    public void setOmsOutTime(String omsOutTime) {
        this.omsOutTime = omsOutTime;
    }

    public String getOmsOutOperator() {
        return omsOutOperator;
    }

    public void setOmsOutOperator(String omsOutOperator) {
        this.omsOutOperator = omsOutOperator;
    }

    public String getPartialShippingTime() {
        return partialShippingTime;
    }

    public void setPartialShippingTime(String partialShippingTime) {
        this.partialShippingTime = partialShippingTime;
    }

    public String getCompleteShippingTime() {
        return completeShippingTime;
    }

    public void setCompleteShippingTime(String completeShippingTime) {
        this.completeShippingTime = completeShippingTime;
    }

    public List<Accessories> getAccessoriesList() {
        return accessoriesList;
    }

    public void setAccessoriesList(List<Accessories> accessoriesList) {
        this.accessoriesList = accessoriesList;
    }

    @Override
    public String toString() {
        return "OriginOrder{" +
                "id=" + id +
                ", sourceNo='" + sourceNo + '\'' +
                ", targetStyle='" + targetStyle + '\'' +
                ", count='" + count + '\'' +
                ", factory='" + factory + '\'' +
                ", complete=" + complete +
                ", outStorageCode='" + outStorageCode + '\'' +
                ", pickingNo='" + pickingNo + '\'' +
                ", pickingOperator='" + pickingOperator + '\'' +
                ", isCollect=" + isCollect +
                ", storageCode='" + storageCode + '\'' +
                ", shipCode='" + shipCode + '\'' +
                ", pickId=" + pickId +
                ", logisticsCode='" + logisticsCode + '\'' +
                ", isOutNo=" + isOutNo +
                ", createTime='" + createTime + '\'' +
                ", createOperator='" + createOperator + '\'' +
                ", planOrderDate='" + planOrderDate + '\'' +
                ", partialShippingTime='" + partialShippingTime + '\'' +
                ", completeShippingTime='" + completeShippingTime + '\'' +
                ", isUrgent=" + isUrgent +
                ", pageSize=" + pageSize +
                ", pageNum=" + pageNum +
                '}';
    }
}
