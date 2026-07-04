package org.example.service.impl;

import org.example.model.Orders;
import org.example.model.Packing;
import org.example.repository.ordersRepository;
import org.example.service.BatchNoService;
import org.example.service.ordersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;


@Service
public class ordersServiceImpl implements ordersService {
    @Autowired
    private ordersRepository ordersRepository;
    @Autowired
    private BatchNoService batchNoService;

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
    public Orders getSkuName(Orders orders){
        return ordersRepository.getSkuName(orders);
    }

    public boolean commitFace(String person){
        int AffectRow = ordersRepository.commitFace(person);
        return AffectRow>0;
    }
    public boolean addRepackInfo(Orders orders){
        return ordersRepository.addRepackInfo(orders) > 0;
    }
    public String validateSku(Packing packing){
        List<Packing> getOrderList =  ordersRepository.getOrderList(packing);
        List<Packing> packingList =  ordersRepository.validateSku(packing);
        if(getOrderList.toArray().length>0){
            if(packingList.toArray().length>0){
                return packingList.get(0).getSkuName()+"，上一箱"+getOrderList.get(0).getSkuNumber()+"件";
            }else{
                return "该SKU不存在";
            }
        }else{
            if(packingList.toArray().length>0){
                return packingList.get(0).getSkuName();
            }else{
                return "该SKU不存在";
            }
        }

    };
    public String commitPackSku(List<Packing> packingList){
        String boxCode = batchNoService.PackBoxBatchNo();
        ordersRepository.insertPackList(packingList,boxCode);
        return boxCode;
    }
    public Map<String,Object> pdaPackSkuRecord(Packing packing){
        int offset = (packing.getPageNum()-1)*packing.getPageSize();
        return ordersRepository.pdaPackSkuRecord(packing,offset);
    }


}
