package org.example.service;

import org.example.model.Orders;

import java.util.List;

public interface RordersService {
    public boolean addOrders(Orders orders);
//    public boolean getOrders(Orders orders);
//    public boolean commitjh(Orders orders);
//    public boolean lackGoods(Orders orders);
//    public int getCommitNum(Orders orders);
    public List<Orders> checkLogs(Orders orders);
//    public List<Orders> getLackGoods();
//    public List<Orders> checkCordersComplete(Orders orders);
//    public List<Orders> getJhLog(Orders orders);
//    public List<Orders> checkSkuStorage(Orders orders);







}
