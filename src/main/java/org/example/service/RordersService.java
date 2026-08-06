package org.example.service;

import org.example.model.Orders;

import java.util.List;
import java.util.Map;

public interface RordersService {
    public boolean addOrders(Orders orders);
    public String QCCommit(Orders orders,String status);
    public Map<String,Object> checkMoreList(Orders orders);
    public List<Orders> checkExportList(Orders orders);
    public List<Orders> checkMoreDetail(Orders orders);
    public boolean HC_addOrders(Orders orders);
    public boolean YY_addOrders(Orders orders);
    public Map<String,Object> checkLogs(Orders orders);
    public Map<String,Object> HC_checkLogs(Orders orders);
    public Map<String,Object> YY_checkLogs(Orders orders);
    public boolean completeMore (List<Orders> orderslist);
    public boolean completeDelMore (Orders orders);
    public List<Orders> checkMoreDbView (Orders orders);
    public List<Orders> getRepairOrders (Orders orders);
    public String commitBadOrders (Orders orders);
    public boolean completeBadOrders (Orders orders);
    public Map<String,Object> checkBadOrdersView(Orders orders);








}
