package org.example.service.impl;

import org.example.model.Orders;
import org.example.repository.ordersRepository;
import org.example.service.ordersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class ordersServiceImpl implements ordersService {
    @Autowired
    private ordersRepository ordersRepository;

    @Override //添加进库位
    public int addOrders(List<Orders> ordersList) {
       int AffectRow = ordersRepository.addOrders(ordersList);
       System.out.println("更新了"+AffectRow+"条记录");
       return AffectRow;
    }
    public boolean getOrders(Orders orders) {
        int AffectRow = ordersRepository.getOrders(orders);
        return AffectRow>0;
    }
    public boolean getSupOrders(Orders orders) {
        int AffectRow = ordersRepository.getSupOrders(orders);
        return AffectRow>0;
    }
    public boolean getOrdersSecond(Orders orders) {
        int AffectRow = ordersRepository.getOrdersSecond(orders);
        return AffectRow>0;
    }
    public boolean getOrdersSecondAll(Orders orders) {
        int AffectRow = ordersRepository.getOrdersSecondAll(orders);
        return AffectRow>0;
    }
    public Orders backOrders(Orders orders) {
        return   ordersRepository.backOrders(orders);

    }
    public Orders backSupOrders(Orders orders) {
        return   ordersRepository.backSupOrders(orders);

    }
    public List<Orders> checkOrders(Orders orders) {
        return ordersRepository.checkOrders(orders);
    }
    public List<Orders> checkingOrders(Orders orders) {
        return ordersRepository.checkingOrders(orders);
    }
    public List<Orders> checkworkView(Orders orders) { return  ordersRepository.checkworkView(orders);}
    public boolean completeOrders(Orders orders) {
        int AffectCount =  ordersRepository.completeOrders(orders);
        return AffectCount>0;
    }
    public boolean setMulgoods(Orders orders) {
        int AffectRow = ordersRepository.setMulgoods(orders);
        return AffectRow>0;
    }
    public String changeRemark(List<Orders> orderslist) {
        int AffectRow = ordersRepository.changeRemark(orderslist);
        if(AffectRow>0){
            return "更新了"+AffectRow+"条记录";
        }else{
            return "更新失败";
        }
    }
    public boolean cancelOrders(List<Orders> orders) {
        try{
            int AffectRow = ordersRepository.cancelOrders(orders);
            return AffectRow>0;
        }catch (Exception e){
            e.printStackTrace();
            return false;
        }
    }
    public boolean completeWork(List<Orders> orders) {
        int AffectRow = ordersRepository.completeWork(orders);
        return AffectRow>0;
    }
    public List<Orders> getEmployee(){
        return ordersRepository.getEmployee();
    }

//    @Override
//    public List<Storage> checkStorageAll(Storage storage) {
//        return storageRepository.checkStorageAll(storage);
//    }
//
//    public boolean changeOrders(Integer logs_id,String changeorders) {
//        int AffectRow = storageRepository.changeOrders(logs_id,changeorders);
//        return AffectRow >0;
//    }
//
//    public boolean changeRemark(List<Storage> storagelist,String remark) {
//        int AffectRow = storageRepository.changeRemark(storagelist,remark);
//        return AffectRow >0;
//    }

//    @Override
//    public List<Storage> checkStorage(Storage storage) {
//       return storageRepository.checkStorage(storage);
//    }
//    public boolean moveStorage(Storage storage) {
//        int AffectRow = storageRepository.moveStorage(storage);
//        return AffectRow >0;
//    }
//    public boolean toQc(List<Storage> storagelist,String dispatcher) {
//        int affectedRowCount = storageRepository.toQc(storagelist,dispatcher);
//        return affectedRowCount > 0;
//    }
//    public boolean setSize(List<Storage> storagelist,String size) {
//        int affectedRowCount = storageRepository.setSize(storagelist,size);
//        return affectedRowCount > 0;
//    }
//    public boolean qcComplete(List<Storage> storagelist) {
//        int AffectRow = storageRepository.qcComplete(storagelist);
//        return AffectRow >0;
//    }
//    public boolean toZip(List<Storage> storagelist) {
//        int AffectRow = storageRepository.toZip(storagelist);
//        return AffectRow >0;
//    }
//    public boolean zipComplete(List<Storage> storagelist) {
//        int AffectRow = storageRepository.zipComplete(storagelist);
//        return AffectRow >0;
//    }
//    public boolean jhComplete(List<Storage> storagelist) {
//        int AffectRow = storageRepository.jhComplete(storagelist);
//        return AffectRow >0;
//    }
//    public boolean toPackage(List<Storage> storagelist) {
//        int AffectRow = storageRepository.toPackage(storagelist);
//        return AffectRow >0;
//    }
//    public boolean packComplete(List<Storage> storagelist) {
//        int AffectRow = storageRepository.packComplete(storagelist);
//        return AffectRow >0;
//    }
//    public boolean outstock(List<Storage> storagelist) {
//        int AffectRow = storageRepository.outstock(storagelist);
//        return AffectRow >0;
//    }
//
//public boolean setUrgent(List<Storage> storageList) {
//    int AffectRow = storageRepository.setUrgent(storageList);
//    return AffectRow >0;
//}

}
