package org.example.service.impl;

import org.example.model.Orders;
import org.example.repository.CordersRepository;
import org.example.repository.RordersRepository;
import org.example.service.CordersService;
import org.example.service.RordersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class RordersServiceImpl implements RordersService {
    @Autowired
    private RordersRepository rordersRepository;

    @Override
    public boolean addOrders(Orders orders) {
        int result = rordersRepository.addOrders(orders);
        return result>0;
    }
//    public boolean getOrders(Orders orders) {
//        int result = cordersRepository.getOrders(orders);
//        return result >0;
//    }
//    public boolean commitjh(Orders orders) {
//        int result = cordersRepository.commitjh(orders);
//        return result >0;
//    }
//    public int getCommitNum(Orders orders) {
//        return cordersRepository.getCommitNum(orders);
//    }
//    public List<Orders> checkOrders(){
//        return cordersRepository.checkOrders();
//    }
//    public List<Orders> getLackGoods(){ return cordersRepository.getLackGoods();}
//    public List<Orders> checkCordersComplete(Orders orders){
//        return cordersRepository.checkOrdersComplete(orders);
//    }
//    public boolean lackGoods(Orders orders){
//        int result = cordersRepository.lackGoods(orders);
//        return result >0;
//    }
    public List<Orders> checkLogs(Orders orders){
        return rordersRepository.checkLogs(orders);
    }
//    public List<Orders> checkSkuStorage(Orders orders){
//        return cordersRepository.checkSkuStorage(orders);
//    }

}
