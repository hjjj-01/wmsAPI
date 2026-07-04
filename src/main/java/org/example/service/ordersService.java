package org.example.service;

import org.example.model.Orders;
import org.example.model.Packing;

import java.util.List;
import java.util.Map;

public interface ordersService {
    public int addOrders(List<Orders> ordersList);
    public boolean getOrders(Orders orders);
    public boolean getSupOrders(Orders orders);
    public Orders backOrders(Orders orders);
    public Orders backSupOrders(Orders orders);
    public List<Orders> checkOrders(Orders orders);
    public List<Orders> checkingOrders(Orders orders);
    public List<Orders> checkworkView(Orders orders);
    public boolean completeOrders(Orders orders);
    public String changeRemark(List<Orders> ordersList);
    public boolean getOrdersSecond(Orders orders);
    public boolean getOrdersSecondAll(Orders orders);
    public boolean setMulgoods(Orders orders);
    public boolean cancelOrders(List<Orders> orders);
    public boolean completeWork(List<Orders> orders);
    public List<Orders> getEmployee();
    public Orders getSkuName(Orders orders);
    public boolean commitFace(String person);
    public boolean addRepackInfo(Orders orders);
    public String validateSku(Packing packing);
    public String commitPackSku(List<Packing> packingList);
    public Map<String,Object> pdaPackSkuRecord(Packing packing);





//    public List<Storage> checkStorageAll( Storage storage );
//
//
//    //修改备注和订单
//    public boolean changeRemark(List<Storage> storagelist,String remark);
//    public boolean changeOrders(Integer logs_id,String changeorders);
//








//    public boolean moveStorage(Storage storage);
//    public List<Storage> checkStorage( Storage storage );






//    public boolean toQc(List<Storage> storagelist,String dispatcher);
//    public boolean setSize(List<Storage> storagelist,String size);
//    public boolean qcComplete(List<Storage> storagelist);
//    public boolean toZip(List<Storage> storagelist);
//    public boolean zipComplete(List<Storage> storagelist);
//    public boolean jhComplete(List<Storage> storagelist);
//    public boolean toPackage(List<Storage> storagelist);
//    public boolean packComplete(List<Storage> storagelist);
//    public boolean outstock(List<Storage> storage);




//    public boolean setUrgent(List<Storage> storageList);







}
