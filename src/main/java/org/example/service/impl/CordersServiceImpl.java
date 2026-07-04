package org.example.service.impl;

import org.example.model.Orders;
import org.example.repository.CordersRepository;
import org.example.repository.ordersRepository;
import org.example.service.CordersService;
import org.example.service.ordersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;


@Service
public class CordersServiceImpl implements CordersService {
    @Autowired
    private CordersRepository cordersRepository;

    @Override
    public boolean addOrders(Orders orders) {
        int result = cordersRepository.addOrders(orders);
        return result>0;
    }
    public boolean getOrders(Orders orders) {
        int result = cordersRepository.getOrders(orders);
        return result >0;
    }
    public boolean commitjh(Orders orders) {
        int result = cordersRepository.commitjh(orders);
        return result >0;
    }
    public int getCommitNum(Orders orders) {
        return cordersRepository.getCommitNum(orders);
    }
    public List<Orders> checkOrders(){
        return cordersRepository.checkOrders();
    }
    public List<Orders> getLackGoods(){ return cordersRepository.getLackGoods();}
    public List<Orders> checkCordersComplete(Orders orders){
        return cordersRepository.checkOrdersComplete(orders);
    }
    public boolean lackGoods(Orders orders){
        int result = cordersRepository.lackGoods(orders);
        return result >0;
    }
    public Map<String, Object> getJhLog(Orders orders){
        int offset = (int) ((orders.getPageNum() - 1) * orders.getPageSize());
        return cordersRepository.getJhLog(orders,offset);
    }
    public List<Orders> checkSkuStorage(Orders orders){
        return cordersRepository.checkSkuStorage(orders);
    }
    public Map<String, Object> getJhMainView(Orders orders){
        int offset = (int) ((orders.getPageNum() - 1) * orders.getPageSize());
        return cordersRepository.getJhMainView(orders,offset);
    }
    public List<Orders> getRepackInfo(String sku){
        return cordersRepository.getRepackInfo(sku);
    }

}
