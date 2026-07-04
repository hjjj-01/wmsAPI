package org.example.service;

import org.example.model.Orders;

import java.util.List;
import java.util.Map;

public interface CordersService {
    public boolean addOrders(Orders orders);
    public boolean getOrders(Orders orders);
    public boolean commitjh(Orders orders);
    public boolean lackGoods(Orders orders);
    public int getCommitNum(Orders orders);
    public List<Orders> checkOrders();
    public List<Orders> getLackGoods();
    public List<Orders> checkCordersComplete(Orders orders);
    public Map<String, Object> getJhLog(Orders orders);
    public List<Orders> checkSkuStorage(Orders orders);
    public Map<String,Object> getJhMainView(Orders orders);
    public List<Orders> getRepackInfo(String sku);







}
