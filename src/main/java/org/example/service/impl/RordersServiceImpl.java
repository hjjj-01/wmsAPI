package org.example.service.impl;

import org.example.model.Orders;
import org.example.repository.CordersRepository;
import org.example.repository.RordersRepository;
import org.example.service.CordersService;
import org.example.service.RordersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service
public class RordersServiceImpl implements RordersService {
    @Autowired
    private RordersRepository rordersRepository;

    @Override
    public boolean addOrders(Orders orders) {
        int result = rordersRepository.addOrders(orders);
        return result>0;
    }
    public String QCCommit(Orders orders, String status) {
        return rordersRepository.QCCommit(orders,status);
    }
    public boolean HC_addOrders(Orders orders) {
        int result = rordersRepository.HC_addOrders(orders);
        return result>0;
    }
    public boolean YY_addOrders(Orders orders) {
        int result = rordersRepository.YY_addOrders(orders);
        return result>0;
    }

    public Map<String,Object> checkLogs(Orders orders){
        Long pageNum = orders.getPageNum() == null ? 1 : orders.getPageNum();
        Long pageSize = orders.getPageSize() == null ? 100 : orders.getPageSize();
        Long offset = (pageNum - 1) * pageSize;

        return  rordersRepository.checkLogs(orders,offset, pageSize);
    }
    public Map<String,Object> YY_checkLogs(Orders orders){
        Long pageNum = orders.getPageNum() == null ? 1 : orders.getPageNum();
        Long pageSize = orders.getPageSize() == null ? 100 : orders.getPageSize();
        Long offset = (pageNum - 1) * pageSize;

        return  rordersRepository.YY_checkLogs(orders,offset, pageSize);
    }
    public Map<String,Object> HC_checkLogs(Orders orders){
        Long pageNum = orders.getPageNum() == null ? 1 : orders.getPageNum();
        Long pageSize = orders.getPageSize() == null ? 100 : orders.getPageSize();
        Long offset = (pageNum - 1) * pageSize;

        return  rordersRepository.HC_checkLogs(orders,offset, pageSize);
    }
    public Map<String,Object> checkMoreList(Orders orders){
        Long pageNum = orders.getPageNum() == null ? 1 : orders.getPageNum();
        Long pageSize = orders.getPageSize() == null ? 200 : orders.getPageSize();
        Long offset = (pageNum - 1) * pageSize;

        return  rordersRepository.checkMoreList(orders,offset, pageSize);
    }
    public List<Orders> checkExportList(Orders orders){
        return  rordersRepository.checkExportList(orders);
    }
    public Map<String,Object> checkBadOrdersView(Orders orders){
        Long pageNum = orders.getPageNum() == null ? 1 : orders.getPageNum();
        Long pageSize = orders.getPageSize() == null ? 500 : orders.getPageSize();
        Long offset = (pageNum - 1) * pageSize;

        return  rordersRepository.checkBadOrdersView(orders,offset,pageSize);
    }
    public List<Orders> checkMoreDetail(Orders orders){
        return  rordersRepository.checkMoreDetail(orders);
    }
    public boolean completeMore (List<Orders> orderslist){
        Integer res = rordersRepository.completeMore(orderslist);
        return res>0;
    }
    public boolean completeDelMore (Orders orders){
        Integer res = rordersRepository.completeDelMore(orders);
        return res>0;
    }
    public List<Orders> checkMoreDbView (Orders orders){
        return  rordersRepository.checkMoreDbView(orders);
    }
    public List<Orders> getRepairOrders (Orders orders){
        return  rordersRepository.getRepairOrders(orders);
    }
    public String commitBadOrders (Orders orders){
        return rordersRepository.commitBadOrders(orders);
    }
    public boolean completeBadOrders(Orders orders){
        Integer res = rordersRepository.completeBadOrders(orders);
        return res>0;
    }

}
