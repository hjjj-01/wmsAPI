package org.example.repository;

import org.example.model.Orders;
import org.example.model.Packing;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;

@Repository
public class ordersRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    //建立订单
    public int addOrders(List<Orders> ordersList){
        String insertOrderSql = "INSERT IGNORE INTO orders_table (orderNo,halforderNo,productNum,remark,createTime,complete) VALUES (?,?,?,?,?,?)";

        // 由于batchUpdate不直接支持返回多个生成的键，我们需要为每个订单单独插入并获取ID
        List<Long> generatedIds = new ArrayList<>();
        try{
            System.out.println("1");
            int[] result = jdbcTemplate.batchUpdate(insertOrderSql, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    Orders orders = ordersList.get(i);
                    ps.setString(1, orders.getOrderNo());
                    ps.setString(2, orders.getHalforderNo());
                    ps.setLong(3, orders.getProductNum());
                    ps.setString(4, orders.getRemark());
                    ps.setString(5, orders.getCreateTime());
                    ps.setString(6, "未发货");
                }

                @Override
                public int getBatchSize() {
                    return ordersList.size();
                }
            });
                int successCount = 0;
                for(int i : result) {
                    if(i > 0)
                        successCount++;
                }
                return successCount;

        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    //拣货取单
    public int getOrders(Orders orders){
        String selectSql = "SELECT * FROM orders_table WHERE orderNo = ? and complete='未发货' ";
        String insertworkSql = "insert into orders_work_table(logs_id,workNo,person,orderStatus,statusTime) values(?,?,?,?,?)";
        String insertSql = "insert into work_logs(logs_id,workNo,person,createTime) values(?,?,?,?)";
        try{
            Long logs_id = jdbcTemplate.query(selectSql, new Object[]{orders.getOrderNo()},rs -> {
                    if (rs.next()) {
                        return rs.getLong("logs_id");
                    }
                    return null;
                });
            if(logs_id != null){
                jdbcTemplate.update(insertSql,logs_id,orders.getWorkNo(),orders.getPerson(),orders.getStatusTime());
                return jdbcTemplate.update(insertworkSql,
                        logs_id,orders.getWorkNo(),orders.getPerson(),"拣货中",orders.getStatusTime());
            }else{
                throw new RuntimeException("查无此订单,请检查单号是否输入错误");
            }
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    //补检取单
    public int getSupOrders(Orders orders){
        String selectSql = "SELECT * FROM orders_table WHERE orderNo = ? ";
        String deltetSql = "delete from orders_work_table where logs_id = ?";
        String insertworkSql = "insert into orders_work_table(logs_id,workNo,person,orderStatus,statusTime) values(?,?,?,?,?)";
//        System.out.println("补检取单");
        try{
            Long logs_id = jdbcTemplate.query(selectSql, new Object[]{orders.getOrderNo()},rs -> {
                if (rs.next()) {
                    return rs.getLong("logs_id");
                }
                return null;
            });
            if(logs_id != null){
                jdbcTemplate.update(deltetSql,logs_id);
                return jdbcTemplate.update(insertworkSql,
                        logs_id,"补检单",orders.getPerson(),"拣货中",orders.getStatusTime());
            }else{
                throw new RuntimeException("查无此订单,请检查单号是否输入错误");
            }
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    //除了拣货的取单-单个
    public int getOrdersSecond(Orders orders){
        String selectSql = "SELECT * FROM orders_work_view WHERE (orderNo = ? or halforderNo = ?) and workNo = ? ";
        String updateworkSql = "update orders_work_table set person = ? , orderStatus = ?,statusTime = ? where work_id = ?";
        try{
            Long work_id = jdbcTemplate.query(selectSql, new Object[]{orders.getOrderNo(),orders.getHalforderNo(),orders.getWorkNo()},rs -> {
                if (rs.next()) {
                    return rs.getLong("work_id");
                }
                return null;
            });
            if(work_id != null){
                return jdbcTemplate.update(updateworkSql,
                        orders.getPerson(),orders.getOrderStatus(),orders.getStatusTime(),work_id);
            }else{
                throw new RuntimeException("查无此订单,请检查单号是否输入错误");
            }
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    //除了拣货的全取单
    public int getOrdersSecondAll(Orders orders){
        String selectSql = "SELECT * FROM orders_work_view WHERE (orderNo = ? or halforderNo = ?)  ";
        String updateworkSql = "update orders_work_table set person = ? , orderStatus = ?,statusTime = ? where logs_id = ?";
        try{
            Long logs_id = jdbcTemplate.query(selectSql, new Object[]{orders.getOrderNo(),orders.getHalforderNo()},rs -> {
                if (rs.next()) {
                    return rs.getLong("logs_id");
                }
                return null;
            });
//            System.out.println(logs_id);
            if(logs_id != null){
                return jdbcTemplate.update(updateworkSql,
                        orders.getPerson(),orders.getOrderStatus(),orders.getStatusTime(),logs_id);
            }else{
                throw new RuntimeException("查无此订单,请检查单号是否输入错误");
            }
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    //拣货回单
    public Orders backOrders(Orders orders){
        String selectSql = "SELECT * FROM orders_work_view WHERE orderNo = ? and workNo = ?  ";
        String updateworkSql = "update orders_work_table set orderStatus = ?,statusTime = ? where logs_id = ? and work_id = ? ";
        String updatelogsSql = "update work_logs set statusTime = ? where logs_id = ? and workNo = ?";
        try{
            Orders existorders = jdbcTemplate.query(selectSql, new Object[]{orders.getOrderNo(),orders.getWorkNo()},rs -> {
                if (rs.next()) {
                    Orders o = new Orders();
                    o.setLogsId(rs.getLong("logs_id"));
                    o.setWorkId(rs.getLong("work_id"));
                    o.setOrderNo(rs.getString("orderNo"));
                    o.setWorkNo(rs.getString("workNo"));
                    o.setPerson(rs.getString("person"));
                    o.setRemark(rs.getString("remark"));
                    o.setOrderStatus(rs.getString("orderStatus"));
                    o.setStatusTime(rs.getString("statusTime"));
                    return o;
                }else{
                    return null;
                }
            });
            if(existorders != null){
                int result1 = jdbcTemplate.update(updatelogsSql,orders.getStatusTime(),existorders.getLogsId(),existorders.getWorkNo());
                int result = jdbcTemplate.update(updateworkSql,"拣货已完成",orders.getStatusTime(),existorders.getLogsId(),existorders.getWorkId());
                if(result > 0){
                    return existorders;
                }else {
                    throw new RuntimeException("更新失败");
                }
            }else{
                throw new RuntimeException("查无此订单,请检查单号和工作号是否输入错误");
            }
        }catch (Exception e){
            e.printStackTrace();
            return null;
        }

    }
    //补检回单
    public Orders backSupOrders(Orders orders){
        String selectSql = "SELECT * FROM orders_work_view WHERE orderNo = ? and workNo = ?  ";
        String insertworkSql = "update orders_work_table set orderStatus = ?,statusTime = ? where logs_id = ? and work_id = ? ";
        try{
            Orders existorders = jdbcTemplate.query(selectSql, new Object[]{orders.getOrderNo(),"补检单"},rs -> {
                if (rs.next()) {
                    Orders o = new Orders();
                    o.setLogsId(rs.getLong("logs_id"));
                    o.setWorkId(rs.getLong("work_id"));
                    o.setOrderNo(rs.getString("orderNo"));
                    o.setWorkNo(rs.getString("workNo"));
                    o.setPerson(rs.getString("person"));
                    o.setRemark(rs.getString("remark"));
                    o.setOrderStatus(rs.getString("orderStatus"));
                    o.setStatusTime(rs.getString("statusTime"));
                    return o;
                }else{
                    return null;
                }
            });
            if(existorders != null){
                int result = jdbcTemplate.update(insertworkSql,"拣货已完成",orders.getStatusTime(),existorders.getLogsId(),existorders.getWorkId());
                if(result > 0){
                    return existorders;
                }else {
                    throw new RuntimeException("更新失败");
                }
            }else{
                throw new RuntimeException("查无此订单,请检查单号和工作号是否输入错误");
            }
        }catch (Exception e){
            e.printStackTrace();
            return null;
        }

    }
    public List<Orders> checkOrders(Orders orders){    
        StringBuilder sql = new StringBuilder("SELECT * FROM orders_work_view WHERE 1=1  ");
        List<Object> params = new ArrayList<>();
        if(orders.getOrderNo() !=null && !orders.getOrderNo().isEmpty()){
            // 处理逗号分隔的多个订单号
            String[] orderNos = orders.getOrderNo().split(",");
            if(orderNos.length > 0) {
                // 构建IN子句
                StringBuilder inClause = new StringBuilder(" and orderNo in (");
                for (int i = 0; i < orderNos.length; i++) {
                    inClause.append("?");
                    if (i < orderNos.length - 1) {
                        inClause.append(",");
                    }
                    params.add(orderNos[i].trim()); // 添加参数并去除可能的空白
                }
                inClause.append(")");
//                inClause.append("and complete = '未发货'");
                sql.append(inClause.toString());
            }
        }
        System.out.println(orders.getOrderStatus());
        if(orders.getOrderStatus() !=null && !orders.getOrderStatus().isEmpty() && !orders.getOrderStatus().equals("拣货未取单")){
            sql.append(" and orderStatus = ? ");
            params.add(orders.getOrderStatus());
        }else if(orders.getOrderStatus().equals("拣货未取单")){
            sql.append(" and orderStatus is NULL");
        }
//        System.out.println(orders.getOrderNo());
        try{
            return jdbcTemplate.query(
                    sql.toString(),
                    (rs,rowNum) -> {

                        Orders o = new Orders();
                        o.setLogsId(rs.getLong("logs_id"));
                        o.setOrderNo(rs.getString("orderNo"));
                        o.setWorkNo(rs.getString("workNo"));
                        o.setPerson(rs.getString("person"));
                        o.setRemark(rs.getString("remark"));
                        o.setOrderStatus(rs.getString("orderStatus"));
                        o.setStatusTime(rs.getString("statusTime"));
                        o.setCreateTime(rs.getString("createTime"));
                        o.setProductNum(rs.getLong("productNum"));
                        return o;
            },params.toArray());

        }catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }
    public List<Orders> checkingOrders(Orders orders){
        StringBuilder sql = new StringBuilder("SELECT * FROM orders_working_view WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if(orders.getOrderNo() !=null && !orders.getOrderNo().isEmpty()){
            // 处理逗号分隔的多个订单号
            String[] orderNos = orders.getOrderNo().split(",");
            if(orderNos.length > 0) {
                // 构建IN子句
                StringBuilder inClause = new StringBuilder(" and orderNo in (");
                for (int i = 0; i < orderNos.length; i++) {
                    inClause.append("?");
                    if (i < orderNos.length - 1) {
                        inClause.append(",");
                    }
                    params.add(orderNos[i].trim()); // 添加参数并去除可能的空白
                }

                inClause.append(")");
//                inClause.append("and complete = '未发货'");
                sql.append(inClause.toString());
            }
        }
        if(orders.getOrderStatus() !=null && !orders.getOrderStatus().isEmpty()){
            sql.append(" and orderStatus = ? ");
            params.add(orders.getOrderStatus());
        }
        if(orders.getPerson() !=null && !orders.getPerson().isEmpty()){
            sql.append(" and person = ? ");
            params.add(orders.getPerson());
        }
//        System.out.println(orders.getOrderNo());
        try{
            return jdbcTemplate.query(
                    sql.toString(),
                    (rs,rowNum) -> {
                        Orders o = new Orders();
                        o.setLogsId(rs.getLong("logs_id"));
                        o.setOrderNo(rs.getString("orderNo"));
                        o.setWorkNo(rs.getString("workNo"));
                        o.setPerson(rs.getString("person"));
                        o.setRemark(rs.getString("remark"));
                        o.setOrderStatus(rs.getString("orderStatus"));
                        o.setStatusTime(rs.getString("statusTime"));
                        o.setCreateTime(rs.getString("createTime"));
                        o.setProductNum(rs.getLong("productNum"));
                        o.setWorkRemark(rs.getString("workRemark"));
                        return o;
                    },params.toArray());

        }catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }
    //查询拣货视图
    public List<Orders> checkworkView(Orders orders){
        StringBuilder sql = new StringBuilder("SELECT * FROM work_logs_view where 1=1 ");
        List<Object> params = new ArrayList<>();

        if(orders.getWorkRemark() != null && !orders.getWorkRemark().isEmpty()){
            sql.append(" and person = ? ");
            params.add(orders.getWorkRemark());
        }
        if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()){
            sql.append(" and createTime between ? and ? ");
            params.add(orders.getCreateTime());
            params.add(orders.getStatusTime());
        }

        sql.append("ORDER BY createTime desc");

        try{
            return jdbcTemplate.query(
                    sql.toString(),
                    (rs,rowNum) -> {
                        Orders o = new Orders();
                        o.setLogsId(rs.getLong("logs_id"));
                        o.setOrderNo(rs.getString("orderNo"));
                        o.setWorkNo(rs.getString("workNo"));
                        o.setPerson(rs.getString("person"));
                        o.setRemark(rs.getString("remark"));
                        o.setOrderStatus(rs.getString("orderStatus"));
                        o.setStatusTime(rs.getString("statusTime"));
                        o.setCreateTime(rs.getString("createTime"));
                        o.setProductNum(rs.getLong("productNum"));
                        return o;
                    },params.toArray()
            );


        }catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }
    public int completeOrders(Orders orders){
        StringBuilder selectSql = new StringBuilder("SELECT * FROM orders_table WHERE 1=1 ");
        StringBuilder updataSql =new StringBuilder("update orders_table set complete = '已发货' where 1=1");
        List<Object> params = new ArrayList<>();
        List<Object> params2 = new ArrayList<>();
        if(orders.getOrderNo() !=null && !orders.getOrderNo().isEmpty()){
            // 处理逗号分隔的多个订单号
            String[] orderNos = orders.getOrderNo().split(",");
            if(orderNos.length > 0) {
                // 构建IN子句
                StringBuilder inClause = new StringBuilder(" and orderNo in (");
                for (int i = 0; i < orderNos.length; i++) {
                    inClause.append("?");
                    if (i < orderNos.length - 1) {
                        inClause.append(",");
                    }
                    params.add(orderNos[i].trim()); // 添加参数并去除可能的空白
                }
                inClause.append(")");
                selectSql.append(inClause.toString());

            }
        }

        try{
            List<Integer> tempList = jdbcTemplate.query(
                    selectSql.toString(),
                    (rs,rowNum) -> {

                        int logs_id = rs.getInt("logs_id");

                        return logs_id;
                    },params.toArray());
            System.out.println(tempList);
            int[] logsID_list = tempList.stream().mapToInt(Integer::intValue).toArray();
            System.out.println(logsID_list);
            if(logsID_list.length > 0){
                StringBuilder inClauseTwo = new StringBuilder(" and logs_id in (");
                for (int i = 0; i < logsID_list.length; i++) {
                    inClauseTwo.append("?");
                    if (i < logsID_list.length - 1) {
                        inClauseTwo.append(",");
                    }
                    params2.add(logsID_list[i]);
                }
                inClauseTwo.append(")");
                updataSql.append(inClauseTwo.toString());
                return jdbcTemplate.update(updataSql.toString(),params2.toArray());
            }else{
                throw new RuntimeException("没有查询到数据");
            }

        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }

    public int changeRemark(List<Orders> ordersList){
        String updateSql = "update orders_table set remark = ? where logs_id = ?";
        try{
            int[] results = jdbcTemplate.batchUpdate(updateSql, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    Orders orders = ordersList.get(i);
                    ps.setString(1, orders.getRemark());
                    ps.setLong(2, orders.getLogsId());
                }
                @Override
                public int getBatchSize() {
                    return ordersList.size();
                }


            });
            int successCount=0;
            for(int result:results){
                if(result > 0){
                    successCount++;
                }
            };
            return successCount;
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    public int setMulgoods (Orders orders){
        String selectSql = "SELECT * FROM orders_table WHERE orderNo = ? ";
        String insertSql = "insert into MulGoods_table (logs_id,MulNum,person,statusTime) values (?,?,?,?)";
        try{
            Long logs_id = jdbcTemplate.query(selectSql, new Object[]{orders.getOrderNo()},rs -> {
                if (rs.next()) {
                    return rs.getLong("logs_id");
                }else{
                    return null;
                }
            });
            return jdbcTemplate.update(insertSql,
                    logs_id,orders.getProductNum(),orders.getPerson(),orders.getStatusTime());
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    //派单
    public int cancelOrders(List<Orders> orderlist){
        String checkSql = "select * from employee_table where person = ?";//查询员工是否存在
        String updateSql = "update orders_work_table set orderStatus = ?,person = ?,statusTime = ?,workRemark = ? where workNo = ? and logs_id = ? ";
        try{
            Orders existPerson = jdbcTemplate.queryForObject(checkSql,(rs,row)->{
                Orders o =  new Orders();
                o.setPerson(rs.getString("person"));
                o.setOrderStatus(rs.getString("orderStatus"));
                return o;
            },orderlist.get(0).getPerson());
            if(existPerson != null){
                try{
                    int count = 0;
                    for(Orders orders : orderlist){
                        jdbcTemplate.update(updateSql,
                                existPerson.getOrderStatus(),
                                orders.getPerson(),
                                orders.getStatusTime(),
                                orders.getWorkRemark(),
                                orders.getWorkNo(),
                                orders.getLogsId());
                        count++;
                    }
                    if(count == orderlist.size()){
                        return count;
                    }else {
                        throw new RuntimeException("派单失败");
                    }
                }catch (Exception e){
                    e.printStackTrace();
                    return 0;
                }

            }else {
                throw new RuntimeException("该员工不存在");
            }

        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    //完成工作
    public int completeWork(List<Orders> orderlist){
        String querySql = "select complete from employee_table where person = ?";//查询完成状态
        String updateSql = "update orders_work_table set orderStatus = ?,statusTime = ? where workNo = ? and logs_id = ? ";
        try{
            Orders existPerson = jdbcTemplate.queryForObject(querySql,(rs,row)->{
                Orders o =  new Orders();
                o.setComplete(rs.getString("complete"));
                return o;
            },orderlist.get(0).getPerson());

            int count = 0;
            for(Orders orders : orderlist){
                jdbcTemplate.update(updateSql,  
                        existPerson.getComplete(),
                        orders.getStatusTime(),
                        orders.getWorkNo(),
                        orders.getLogsId());
                count++;
            }
            if(count == orderlist.size()){
                return count;
            }else {
                throw new RuntimeException("派单失败");
            }
        }catch (Exception e){
            e.printStackTrace();
            return 0;

        }
    }
    //查询员工表
    public List<Orders> getEmployee(){
        String selectSql = "select * from employee_table";
        return jdbcTemplate.query(selectSql,(rs,row)->{
            Orders orders = new Orders();
            orders.setPerson(rs.getString("person"));
            orders.setOrderStatus(rs.getString("orderStatus"));
            orders.setComplete(rs.getString("complete"));
            return orders;
        });
    }

    //查询商品名称
    public Orders getSkuName(Orders orders) {
        String sql = "select * from sku_table where sku = ? limit 1";

        List<Orders> list = jdbcTemplate.query(sql, (rs, rowNum) -> {
            Orders o = new Orders();
            o.setShopName(rs.getString("shop_name"));
            return o;
        }, orders.getSku());

        return list.isEmpty() ? null : list.get(0);
    }

    public int commitFace(String person){
        String sql = "insert into face_table (person) values(?)";
        return jdbcTemplate.update(sql,person);
    }
    public int addRepackInfo(Orders orders){
        String sql = "insert into repack_table (order_no,sku,shopping,person,create_time,all_num) values(?,?,?,?,?,?)";
        return jdbcTemplate.update(sql,orders.getOrderNo(),orders.getSku(),orders.getShopping(),orders.getPerson(),orders.getCreateTime(),orders.getAllNum());
    }

    public List<Packing> validateSku(Packing packing){
        String sql = "select * from packing_sku_to_name_table where sku = ?";
        return jdbcTemplate.query(sql,new Object[]{packing.getSku()},(rs,row)->{
            Packing p = new Packing();
            p.setSkuName(rs.getString("sku_name"));
            return p;
        });
    }
    public List<Packing> getOrderList(Packing packing){
        String sql = "select * from packing_order_table where sku = ?";
        return jdbcTemplate.query(sql,new Object[]{packing.getSku()},(rs,row)-> {
            Packing p = new Packing();
            p.setSku(rs.getString("sku"));
            p.setSkuNumber(rs.getInt("sku_number"));
            return p;
        });
    }

    public boolean insertPackList(List<Packing> packingList,String boxCode){
        String sql = "insert into packing_order_table (box_code,sku,sku_number,total_weight,create_time,complete) values(?,?,?,?,?,?)";
        return jdbcTemplate.update(sql,boxCode,packingList.get(0).getSku(),packingList.get(0).getSkuNumber(),packingList.get(0).getTotalWeight(),new Date(),1) > 0;
    }
    public Map<String,Object> pdaPackSkuRecord(Packing packing,int offset){
        StringBuilder sql = new StringBuilder("select * from packing_order_view where complete = 1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from packing_order_view where complete = 1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(packing.getSku() != null && !packing.getSku().equals("")){
            sql.append(" and sku = ?");
            countSql.append(" and sku = ?");
            params.add(packing.getSku());
            countParams.add(packing.getSku());
        }

        sql.append(" order by packing_order_id limit ?,?");
        params.add(offset);
        params.add(packing.getPageSize());

        Map<String,Object> map = new HashMap<>();
        List<Packing> list = jdbcTemplate.query(sql.toString(),params.toArray(),(rs,row)-> {
            Packing p = new Packing();
            p.setBoxCode(rs.getString("box_code"));
            p.setSku(rs.getString("sku"));
            p.setSkuName(rs.getString("sku_name"));
            p.setSkuNumber(rs.getInt("sku_number"));
            p.setTotalWeight(rs.getDouble("total_weight"));
            p.setCreateTime(rs.getString("create_time"));
            return p;
        });
        int total = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);
        map.put("list",list);
        map.put("total",total);
        return map;

    }
}
