package org.example.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Orders {
    private Long logs_id;
    private Long work_id;
    private Long btoc_id;
    private String orderNo;
    private String halforderNo;
    private Long productNum;
    private Long commitNum;
    private String remark;
    private String createTime;
    private String person;
    private String storage_info;
    private String orderStatus;
    private String statusTime;
    private String workNo;
    private Long MulNum;
    private String complete;
    private String sku;
    private String storage;
    private String personJH;
    private String cstyle;
    private String urgent;
    private String shopName;
    private String workRemark;

    public Long getLogsId(){
        return logs_id;
    }
    public void setLogsId(Long logs_id){
        this.logs_id = logs_id;
    }
    public Long getWorkId(){
        return work_id;
    }
    public void setWorkId(Long work_id){
        this.work_id = work_id;}
    public Long getBtocId(){
        return btoc_id;
    }
    public void setBtocId(Long btoc_id){
        this.btoc_id = btoc_id;
    }
    public String getSku(){
        return sku;
    }
    public void setSku(String sku){
        this.sku = sku;
    }
    public String getPersonJH(){
        return personJH;
    }
    public void setPersonJH(String personJH){
        this.personJH = personJH;
    }
    public String getStorage(){
        return storage;
    }
    public void setStorage(String storage) {
        this.storage = storage;
    }
    public Long getCommitNum(){
        return commitNum;
    }
    public String getCstyle(){
        return cstyle;
    }
    public void setCstyle(String cstyle){
        this.cstyle = cstyle;
    }
    public void setCommitNum(Long commitNum){
        this.commitNum = commitNum;

    }
    public String getShopName(){
        return shopName;
    }
    public void setShopName(String shopName){
        this.shopName = shopName;
    }
    public String getUrgent(){
        return urgent;
    }
    public void setUrgent(String urgent){
        this.urgent = urgent;
    }
    public String getOrderNo(){
        return orderNo;
    }
    public void setOrderNo(String orderNo){
        this.orderNo = orderNo;
    }
    public String getHalforderNo(){
        return halforderNo;
    }
    public void setHalforderNo(String halforderNo){
        this.halforderNo = halforderNo;
    }
    public Long getProductNum(){
        return productNum;
    }
    public void setProductNum(Long productNum){
        this.productNum = productNum;
    }
    public String getRemark() {
        return remark;
    }
    public void setRemark(String remark) {
        this.remark = remark;
    }
    public String getCreateTime() {
        return createTime;
    }
    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
    public String getPerson() {
        return person;
    }
    public void setPerson(String person) {
        this.person = person;
    }
    public String getStorage_info() {
        return storage_info;
    }
    public void setStorage_info(String storage_info) {
        this.storage_info = storage_info;
    }
    public String getOrderStatus() {
        return orderStatus;
    }
    public void setOrderStatus(String orderStatus) {
        this.orderStatus = orderStatus;
    }
    public String getStatusTime() {
        return statusTime;
    }
    public void setStatusTime(String inStatusTime) {
        this.statusTime = inStatusTime;
    }
    public String getWorkNo() {
        return workNo;
    }
    public void setWorkNo(String workNo) {
        this.workNo = workNo;
    }
    public Long getMulNum() {
        return MulNum;
    }
    public void setMulNum(Long MulNum) {
        this.MulNum = MulNum;
    }
    public String getComplete() {
        return complete;
    }
    public void setComplete(String complete) {
        this.complete = complete;
    }
    public String getWorkRemark() {
        return workRemark;
    }
    public void setWorkRemark(String workRemark) {
        this.workRemark = workRemark;
    }
    
    @Override
    public String toString() {
        return "Orders{" +
//                "logs_id=" + logs_id +
//                ", work_id=" + work_id +
                ", btoc_id=" + btoc_id +
//                ", orderNo='" + orderNo + '\'' +
//                ", halforderNo='" + halforderNo + '\'' +
                ", productNum=" + productNum +
//                ", remark='" + remark + '\'' +
                ", createTime='" + createTime + '\'' +
                ", person='" + person + '\'' +
//                ", storage_info='" + storage_info + '\'' +
//                ", orderStatus='" + orderStatus + '\'' +
                ", statusTime='" + statusTime + '\'' +
//                ", workNo='" + workNo + '\'' +
//                ", MulNum=" + MulNum +
                ", complete='" + complete + '\'' +
                ", sku='" + sku + '\'' +
                ", storage='" + storage + '\'' +
                ", personJH='" + personJH + '\'' +
                '}';
    }
}
