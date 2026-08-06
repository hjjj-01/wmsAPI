package org.example.model;

import java.math.BigDecimal;
import java.util.List;

public class Accessories {
    private String flCode;
    private String flAllName;
    private String flName;
    private String flType;
    private String flColor;
    private String flUnit;
    private String flStatus;
    private Integer flNumber;
    private String createTime;
    private String createOperator;
    private String flBoxCode;
    private Integer pageSize;
    private Integer pageNum;
    private Integer allNum;
    private Integer isTuning;
    private String tuningWaveCode;
    private Integer materialType;
    private String storageCode;
    private BigDecimal storageNumber;
    private Integer complete;
    private String pickingNo;
    private String productionNo;
    private String remark;
    private String startTime;
    private String endTime;
    private String pickingOperator;
    private String inStorageCode;
    private String imageUrl;
    private Integer id;
    private String reason;
    private BigDecimal demand;
    private BigDecimal stockNumber;
    private BigDecimal directNumber;
    private BigDecimal mineNumber;
    private Integer isAssign;
    private BigDecimal occupyNumber;
    private BigDecimal availableNumber;
    private Integer fatherId;
    private Integer MainId;
    // 库位级库存列表，用于生成拣货单时按库位分配和记录拣货明细
    private List<Accessories> locationInventory;
    private BigDecimal realNumber;
    private Integer shipComplete;
    private BigDecimal stockDiff;
    private BigDecimal extraNumber;
    private Integer isFrozen;
    private String factory;
    private BigDecimal demandNumber;
    private Integer userId;

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public BigDecimal getDemandNumber() {
        return demandNumber;
    }

    public void setDemandNumber(BigDecimal demandNumber) {
        this.demandNumber = demandNumber;
    }

    public String getFactory() {
        return factory;
    }

    public void setFactory(String factory) {
        this.factory = factory;
    }

    public Integer getIsFrozen() {
        return isFrozen;
    }

    public void setIsFrozen(Integer isFrozen) {
        this.isFrozen = isFrozen;
    }

    public BigDecimal getExtraNumber() {
        return extraNumber;
    }

    public void setExtraNumber(BigDecimal extraNumber) {
        this.extraNumber = extraNumber;
    }

    public BigDecimal getStockDiff() {
        return stockDiff;
    }

    public void setStockDiff(BigDecimal stockDiff) {
        this.stockDiff = stockDiff;
    }

    public Integer getShipComplete() {
        return shipComplete;
    }

    public void setShipComplete(Integer shipComplete) {
        this.shipComplete = shipComplete;
    }

    public BigDecimal getRealNumber() {
        return realNumber;
    }

    public void setRealNumber(BigDecimal realNumber) {
        this.realNumber = realNumber;
    }

    public Integer getMainId() {
        return MainId;
    }

    public void setMainId(Integer mainId) {
        MainId = mainId;
    }

    public Integer getFatherId() {
        return fatherId;
    }

    public void setFatherId(Integer fatherId) {
        this.fatherId = fatherId;
    }

    public List<Accessories> getLocationInventory() {
        return locationInventory;
    }

    public void setLocationInventory(List<Accessories> locationInventory) {
        this.locationInventory = locationInventory;
    }

    public BigDecimal getAvailableNumber() {
        return availableNumber;
    }

    public void setAvailableNumber(BigDecimal availableNumber) {
        this.availableNumber = availableNumber;
    }

    public BigDecimal getStorageNumber() {
        return storageNumber;
    }

    public BigDecimal getDemand() {
        return demand;
    }

    public BigDecimal getStockNumber() {
        return stockNumber;
    }

    public BigDecimal getDirectNumber() {
        return directNumber;
    }

    public BigDecimal getMineNumber() {
        return mineNumber;
    }

    public void setStorageNumber(BigDecimal storageNumber) {
        this.storageNumber = storageNumber;
    }

    public void setDemand(BigDecimal demand) {
        this.demand = demand;
    }

    public void setStockNumber(BigDecimal stockNumber) {
        this.stockNumber = stockNumber;
    }

    public void setDirectNumber(BigDecimal directNumber) {
        this.directNumber = directNumber;
    }

    public void setMineNumber(BigDecimal mineNumber) {
        this.mineNumber = mineNumber;
    }

    public BigDecimal getOccupyNumber() {
        return occupyNumber;
    }

    public void setOccupyNumber(BigDecimal occupyNumber) {
        this.occupyNumber = occupyNumber;
    }

    public Integer getIsAssign() {
        return isAssign;
    }

    public void setIsAssign(Integer isAssign) {
        this.isAssign = isAssign;
    }



    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getInStorageCode() {
        return inStorageCode;
    }

    public void setInStorageCode(String inStorageCode) {
        this.inStorageCode = inStorageCode;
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

    public String getPickingOperator() {
        return pickingOperator;
    }

    public void setPickingOperator(String pickingOperator) {
        this.pickingOperator = pickingOperator;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getProductionNo() {
        return productionNo;
    }

    public void setProductionNo(String productionNo) {
        this.productionNo = productionNo;
    }

    public String getPickingNo() {
        return pickingNo;
    }

    public void setPickingNo(String pickingNo) {
        this.pickingNo = pickingNo;
    }

    public Integer getComplete() {
        return complete;
    }

    public void setComplete(Integer complete) {
        this.complete = complete;
    }

    public String getCreateOperator() {
        return createOperator;
    }

    public void setCreateOperator(String createOperator) {
        this.createOperator = createOperator;
    }



    public String getStorageCode() {
        return storageCode;
    }

    public void setStorageCode(String storageCode) {
        this.storageCode = storageCode;
    }

    public Integer getMaterialType() {
        return materialType;
    }

    public void setMaterialType(Integer materialType) {
        this.materialType = materialType;
    }

    public String getTuningWaveCode() {
        return tuningWaveCode;
    }

    public void setTuningWaveCode(String tuningWaveCode) {
        this.tuningWaveCode = tuningWaveCode;
    }

    public Integer getIsTuning() {
        return isTuning;
    }

    public void setIsTuning(Integer isTuning) {
        this.isTuning = isTuning;
    }

    public String getFlCode() {
        return flCode;
    }

    public void setFlCode(String flCode) {
        this.flCode = flCode;
    }

    public String getFlAllName() {
        return flAllName;
    }

    public void setFlAllName(String flAllName) {
        this.flAllName = flAllName;
    }

    public String getFlName() {
        return flName;
    }

    public void setFlName(String flName) {
        this.flName = flName;
    }

    public String getFlType() {
        return flType;
    }

    public void setFlType(String flType) {
        this.flType = flType;
    }

    public String getFlUnit() {
        return flUnit;
    }

    public void setFlUnit(String flUnit) {
        this.flUnit = flUnit;
    }

    public String getFlStatus() {
        return flStatus;
    }

    public void setFlStatus(String flStatus) {
        this.flStatus = flStatus;
    }

    public Integer getFlNumber() {
        return flNumber;
    }

    public void setFlNumber(Integer flNumber) {
        this.flNumber = flNumber;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getFlBoxCode() {
        return flBoxCode;
    }

    public void setFlBoxCode(String flBoxCode) {
        this.flBoxCode = flBoxCode;
    }

    public String getFlColor() {
        return flColor;
    }

    public void setFlColor(String flColor) {
        this.flColor = flColor;
    }

    public Integer getPageSize() {
        return pageSize == null ? 200 : pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getPageNum() {
        return pageNum == null ? 1 : pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public Integer getAllNum() {
        return allNum;
    }

    public void setAllNum(Integer allNum) {
        this.allNum = allNum;
    }

    @Override
    public String toString() {
        return "Accessories{" +
                "id=" + id +
                ", flCode='" + flCode + '\'' +
                ", flName='" + flName + '\'' +
                ", flAllName='" + flAllName + '\'' +
                ", flType='" + flType + '\'' +
                ", flColor='" + flColor + '\'' +
                ", flUnit='" + flUnit + '\'' +
                ", flNumber=" + flNumber +
                ", flBoxCode='" + flBoxCode + '\'' +
                ", storageCode='" + storageCode + '\'' +
                ", storageNumber=" + storageNumber +
                ", occupyNumber=" + occupyNumber +
                ", stockNumber=" + stockNumber +
                ", demandNumber=" + demandNumber +
                ", complete=" + complete +
                ", fatherId=" + fatherId +
                ", MainId=" + MainId +
                ", pickingNo='" + pickingNo + '\'' +
                ", pickingOperator='" + pickingOperator + '\'' +
                ", isFrozen=" + isFrozen +
                ", stockDiff=" + stockDiff +
                ", materialType=" + materialType +
                ", reason='" + reason + '\'' +
                ", pageSize=" + pageSize +
                ", pageNum=" + pageNum +
                '}';
    }
}
