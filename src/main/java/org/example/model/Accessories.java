package org.example.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public class Accessories {
    private String flCode;
    private String flAllName;
    private String flName;
    private String flType;
    private String flColor;
    /** 辅料供应商，对应 fl_detail_table.supplier。 */
    private String supplier;
    private String flUnit;
    private String flStatus;
    private Integer flNumber;
    private BigDecimal flNumbers;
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
    private String stocktakeStartDate;
    private String stocktakeTime;
    public String getStocktakeTime() { return stocktakeTime; }
    public void setStocktakeTime(String value) { stocktakeTime = value; }
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean includeAccessoryStocktakeHistory;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String accessoryStocktakeStatus;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String lastAccessoryStocktakeDate;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean includeLocationStocktakeHistory;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean locationStocktaken;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String lastLocationStocktakeTime;

    public Boolean getIncludeAccessoryStocktakeHistory() { return includeAccessoryStocktakeHistory; }
    public void setIncludeAccessoryStocktakeHistory(Boolean value) { includeAccessoryStocktakeHistory = value; }
    public String getAccessoryStocktakeStatus() { return accessoryStocktakeStatus; }
    public void setAccessoryStocktakeStatus(String value) { accessoryStocktakeStatus = value; }
    public String getLastAccessoryStocktakeDate() { return lastAccessoryStocktakeDate; }
    public void setLastAccessoryStocktakeDate(String value) { lastAccessoryStocktakeDate = value; }
    public Boolean getIncludeLocationStocktakeHistory() { return includeLocationStocktakeHistory; }
    public void setIncludeLocationStocktakeHistory(Boolean value) { includeLocationStocktakeHistory = value; }
    public Boolean getLocationStocktaken() { return locationStocktaken; }
    public void setLocationStocktaken(Boolean value) { locationStocktaken = value; }
    public String getLastLocationStocktakeTime() { return lastLocationStocktakeTime; }
    public void setLastLocationStocktakeTime(String value) { lastLocationStocktakeTime = value; }

    private String stocktakeEndDate;
    private String productionStartDate;
    private String productionEndDate;

    public String getStocktakeStartDate() { return stocktakeStartDate; }
    public void setStocktakeStartDate(String value) { stocktakeStartDate = value; }
    public String getStocktakeEndDate() { return stocktakeEndDate; }
    public void setStocktakeEndDate(String value) { stocktakeEndDate = value; }
    public String getProductionStartDate() { return productionStartDate; }
    public void setProductionStartDate(String value) { productionStartDate = value; }
    public String getProductionEndDate() { return productionEndDate; }
    public void setProductionEndDate(String value) { productionEndDate = value; }
    private String endTime;
    private String pickingOperator;
    private String inStorageCode;
    /** 入库批次，对应 fl_in_storage_table.batch。 */
    private String batch;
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
    private BigDecimal totalDemandNumber;
    private String transactionType;
    /** 单个辅料的标准重量，单位：克。 */
    private BigDecimal standardWeight;
    /** 称重盘点参考数量，仅映射 virtual_number，不参与库存作业计算。 */
    private BigDecimal virtualNumber;
    /** 最近一次按重量盘点录入的总重量，单位：克，对应 fl_inventory_table.stocktake_weight。 */
    private BigDecimal stocktakeWeight;
    /** 最近一次维护标准重量的盘点人，对应 fl_detail_table.standard_user。 */
    private String standardUser;

    public String getStandardUser() {
        return standardUser;
    }

    public void setStandardUser(String standardUser) {
        this.standardUser = standardUser;
    }
    /** 查询条件：null 全部，true 已盘点，false 未盘点。 */
    private Boolean hasStocktake;
    private Boolean hasProductionDate;
    public Boolean getHasProductionDate() { return hasProductionDate; }
    public void setHasProductionDate(Boolean value) { hasProductionDate = value; }
    /** 查询条件：null 全部，true 已登记标准克重，false 未登记。 */
    private Boolean hasStandardWeight;

    public Boolean getHasStocktake() {
        return hasStocktake;
    }

    public void setHasStocktake(Boolean hasStocktake) {
        this.hasStocktake = hasStocktake;
    }

    public Boolean getHasStandardWeight() {
        return hasStandardWeight;
    }

    public void setHasStandardWeight(Boolean hasStandardWeight) {
        this.hasStandardWeight = hasStandardWeight;
    }

    public BigDecimal getVirtualNumber() {
        return virtualNumber;
    }

    public void setVirtualNumber(BigDecimal virtualNumber) {
        this.virtualNumber = virtualNumber;
    }

    public BigDecimal getStocktakeWeight() {
        return stocktakeWeight;
    }

    public void setStocktakeWeight(BigDecimal stocktakeWeight) {
        this.stocktakeWeight = stocktakeWeight;
    }
    /** 最近一次维护标准重量时的清点总件数，映射 fl_detail_table.standard_number。 */
    private Integer standardNumber;
    /** 标准重量维护时实测的总件数。 */
    private Integer totalPieces;
    /** 标准重量维护时实测的总重量，单位：克。 */
    private BigDecimal totalWeight;

    public BigDecimal getStandardWeight() {
        return standardWeight;
    }

    public void setStandardWeight(BigDecimal standardWeight) {
        this.standardWeight = standardWeight;
    }

    public Integer getStandardNumber() {
        return standardNumber;
    }

    public void setStandardNumber(Integer standardNumber) {
        this.standardNumber = standardNumber;
    }

    public Integer getTotalPieces() {
        return totalPieces;
    }

    public void setTotalPieces(Integer totalPieces) {
        this.totalPieces = totalPieces;
    }

    public BigDecimal getTotalWeight() {
        return totalWeight;
    }

    public void setTotalWeight(BigDecimal totalWeight) {
        this.totalWeight = totalWeight;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }

    public BigDecimal getFlNumbers() {
        return flNumbers;
    }

    public void setFlNumbers(BigDecimal flNumbers) {
        this.flNumbers = flNumbers;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public BigDecimal getTotalDemandNumber() {
        return totalDemandNumber;
    }

    public void setTotalDemandNumber(BigDecimal totalDemandNumber) {
        this.totalDemandNumber = totalDemandNumber;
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

    public String getBatch() {
        return batch;
    }

    public void setBatch(String batch) {
        this.batch = batch;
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

    public String getSupplier() {
        return supplier;
    }

    public void setSupplier(String supplier) {
        this.supplier = supplier;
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
