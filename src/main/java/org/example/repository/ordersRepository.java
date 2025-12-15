package org.example.repository;

import org.example.model.Orders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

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
    public List<Orders> checkworkView(Orders orders){
        String sql = "SELECT * FROM work_logs_view ORDER BY createTime desc  ";

        try{
            return jdbcTemplate.query(
                    sql,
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
                    }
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

    //入库
    //storage是上传的数据
//    public int insertStorage(Storage storage){
//        // 先查询该订单是否已存在
//        String selectSql = "SELECT * FROM orders_table WHERE orders = ? AND disable = '未结单'";
//        try {
//            //查询结果映射为一个storage对象
//            //queryForObject，这个方法期望返回一条且仅有一条记录。如果查询结果为空（0条）或者多于一条，就会抛出异常
//            //existingStorage已存在的库存表的记录
//            List<Storage> existingStorage = jdbcTemplate.query(selectSql, new Object[]{storage.getOrders()},
//                (rs, rowNum) -> {
//                    Storage s = new Storage();
//                    s.setId(rs.getLong("logs_id"));
//                    s.setOrders(rs.getString("orders"));
//                    s.setUrgent(rs.getString("urgent"));
//                    s.setStatus(rs.getString("status"));
//                    s.setDisable(rs.getString("disable"));
//                    s.setComplete(rs.getString("complete"));
//                    return s;
//                });
//
//
//            if(existingStorage.isEmpty()){
//                    throw new RuntimeException("查无此订单,请检查单号和工作是否输入错误");
//            }else{
//                //订单存在情况
//                //阶段入库完成，更新状态
//                String stperson = storage.getPerson();
//                String stComplete = storage.getComplete();
//                String updataStstusSql = "update orders_table set status = ? where orders = ?";
//                if(stComplete.equals( "已完成") && stperson.equals("拣货")){
//                    jdbcTemplate.update(updataStstusSql,"拣货已完成",storage.getOrders());
//                }else if(stComplete.equals( "已完成") && stperson.equals("质检")){
//                    jdbcTemplate.update(updataStstusSql,"质检已完成",storage.getOrders());
//                }else if(stComplete.equals( "已完成") && stperson.equals("打包")){
//                    jdbcTemplate.update(updataStstusSql,"打包已完成",storage.getOrders());
//                }else if(stComplete.equals( "已完成") && stperson.equals("压包")){
//                    jdbcTemplate.update(updataStstusSql,"待压包",storage.getOrders());
//                }
//
//                    //查询库位登记表的记录，无记录直接插入，有记录累加数量
//                   String stocksql = "select * from stock_table where logs_id = ? and storage = ? and person = ?";
//                   List<Stock> existStock = jdbcTemplate.query(stocksql, new Object[]{existingStorage.get(0).getId(),storage.getStorage1(),storage.getPerson()},
//                           (rs,rowNum)->{
//                               Stock s = new Stock();
//                               s.setLogsId(rs.getLong("logs_id"));
//                               s.setStorage(rs.getString("storage"));
//                               s.setNumber(rs.getString("number"));
//                               s.setPerson(rs.getString("person"));
//                               return s;
//                           });
//                   if(existStock.isEmpty()){
//                        //没有此库位 直接插入
//                       String insertStockSql = "insert into stock_table (logs_id,storage,number,person) values (?,?,?,?)";
//                       return jdbcTemplate.update(insertStockSql,
//                               existingStorage.get(0).getId(),
//                               storage.getStorage1(),
//                               storage.getNumber1(),
//                               storage.getPerson());
//                   }else{
//                       //有此库位 累加数量
//                       String[] oldParts = existStock.get(0).getNumber().split("/");
//                       String[] newParts = storage.getNumber1().split("/");
//                       if(oldParts.length != 2 || newParts.length != 2){
//                           throw new RuntimeException("数量异常");
//                       }else{
//                           int oldBoard = Integer.parseInt(oldParts[0]);
//                           int oldBox = Integer.parseInt(oldParts[1]);
//                           int newBoard = Integer.parseInt(newParts[0]);
//                           int newBox = Integer.parseInt(newParts[1]);
//                           try{
//                               String newNumber = (oldBoard + newBoard) + "/" + (oldBox + newBox);
//                               String addStockql = "update stock_table set number = ? where logs_id = ? and storage = ? and person = ?";
//                               return jdbcTemplate.update(addStockql, newNumber, existStock.get(0).getLogsId(),storage.getStorage1(),storage.getPerson());
//                           }catch (RuntimeException e){
//                               throw e;
//                           }
//
//                       }
//                   }
//
//
//            }
//        } catch (RuntimeException e){
//                throw e;
//        }
//    }



    //条件查询所有订单
//    public List<Storage> checkStorageAll(Storage storage) {
//        StringBuilder sql = new StringBuilder("SELECT * FROM orders_stock_view WHERE 1=1");
//        List<Object> parms = new java.util.ArrayList<>();
//        if(storage.getOrders() != null && !storage.getOrders().trim().isEmpty()) {
//            sql.append(" AND orders LIKE ?");
//            parms.add("%"+storage.getOrders()+"%");
//        }
//        if(storage.getStatus() != null && !storage.getStatus().trim().isEmpty()) {
//            sql.append(" AND status LIKE ?");
//            parms.add("%" + storage.getStatus() + "%");
//        }
//
//        if(storage.getDisable() != null && !storage.getDisable().trim().isEmpty()){
//            sql.append(" AND disable LIKE ?");
//            parms.add("%"+storage.getDisable()+"%");
//        }
//        if(storage.getUrgent() != null && !storage.getUrgent().trim().isEmpty()){
//            sql.append(" AND urgent LIKE ?");
//            parms.add("%"+storage.getUrgent()+"%");
//        }
//        if(storage.getPerson() != null && !storage.getPerson().trim().isEmpty()){
//            sql.append(" AND persons LIKE ?");
//            parms.add("%"+storage.getPerson()+"%");
//        }
//        try{
//            return jdbcTemplate.query(
//                    sql.toString(),
//                    (rs, rowNum) -> {
//                        Storage s = new Storage();
//                        s.setId(rs.getLong("logs_id"));
//                        s.setOrders(rs.getString("orders"));
//                        s.setUrgent(rs.getString("urgent"));
//                        s.setDisable(rs.getString("disable"));
//                        s.setStatus(rs.getString("status"));
//                        s.setSize(rs.getString("size"));
//                        s.setRemark(rs.getString("remark"));
//                        s.setPerson(rs.getString("persons"));
//                        s.setStorage1(rs.getString("storage_info"));
//
//                        return s;
//                    },
//                    parms.toArray()
//            );
//        }catch (Exception e){
//            throw new RuntimeException(e.getMessage());
//        }
//
//    }


    //设置备注
//    public int changeRemark(List<Storage> storagelist,String remark) {
//        String sql = "UPDATE storage_table_2 SET remark = ? WHERE orders = ? ";
//        // 使用批量更新
//        int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//            @Override
//            public void setValues(PreparedStatement ps, int i) throws java.sql.SQLException {
//                Storage storage = storagelist.get(i);
//                ps.setString(1, remark);
//                ps.setString(2, storage.getOrders());
//            }
//
//            @Override
//            public int getBatchSize() {
//                return storagelist.size();
//            }
//        });
//
//        // 返回成功更新的记录数
//        int successCount = 0;
//        for (int result : results) {
//            if (result > 0) {
//                successCount++;
//            }
//        }
//        System.out.println("批量备注完成，成功更新: " + successCount + " 条记录");
//        return successCount;
//    }
//
//    //改变订单号
//    public int changeOrders(Integer logs_id,String changeorders){
//        String updateSql = "update storage_table_2 set orders = ? where logs_id = ?";
//        return jdbcTemplate.update(updateSql,changeorders,logs_id);
//    }


//移库
//    //移库
//    public int moveStorage(Storage storage){
//        // 参数校验
//        if (storage.getOrders() == null || storage.getOrders().isEmpty()) {
//            throw new IllegalArgumentException("orders 不能为空");
//        }
//        if (storage.getTransit() == null || storage.getTransit().isEmpty()) {
//            throw new IllegalArgumentException("transit 不能为空");
//        }
//        if (storage.getNumber1() == null || storage.getNumber1().trim().isEmpty()) {
//            throw new IllegalArgumentException("number1 不能为空");
//        }
//        if (storage.getStorage1() == null || storage.getStorage1().isEmpty()) {
//            throw new IllegalArgumentException("storage1 不能为空");
//        }
//
//        // 查询现有记录
//        String selectSql = "SELECT * FROM storage_table WHERE orders = ?";
//        Storage existing = jdbcTemplate.queryForObject(selectSql, new Object[]{storage.getOrders()}, (rs, rowNum) -> {
//            Storage s = new Storage();
//            s.setOrders(rs.getString("orders"));
//            s.setUrgent(rs.getString("urgent"));
//            s.setStatus(rs.getString("status"));
//            s.setDisable(rs.getString("disable"));
//            s.setStorage1(rs.getString("storage1"));
//            s.setNumber1(rs.getString("number1"));
//
//            return s;
//        });
//
//        // 找到来源库位所在列
//        try{
//            String sourceStorageName = storage.getTransit();// 源库位名
//            String moveQty = storage.getNumber1();// 移动板箱数
//            String sourceNumberCol;
//            String oldNumber;
//            if (sourceStorageName.equals(existing.getStorage1())) {
//                sourceNumberCol = "number1";
//                oldNumber =subStringNumbers(existing.getNumber1(),moveQty);
//
//            } else {
//                throw new IllegalArgumentException("未找到来源库位: " + sourceStorageName);
//            }
//            String updateOldSql = "UPDATE storage_table SET " + sourceNumberCol + " = ?"  + " WHERE orders = ?";
//            updateStorage(existing, storage);
//            jdbcTemplate.update(updateOldSql, oldNumber, storage.getOrders());
//            setNull(existing);
//            return 1;
//
//        }catch (Exception e){
//            throw new RuntimeException(e.getMessage());
//        }
//    }
    //条件查询所有订单
//    // 字符串数量累加工具方法
//    private String addStringNumbers(String existing, String newValue) {
//        if (existing == null || existing.trim().isEmpty()) {
//            return newValue;
//        }
//        if (newValue == null || newValue.trim().isEmpty()) {
//            return existing;
//        }
//
//        try {
//            // 解析格式 "1/3" -> 板数=1, 箱数=3
//            String[] existingParts = existing.split("/");
//            String[] newParts = newValue.split("/");
//
//            if (existingParts.length == 2 && newParts.length == 2) {
//                int existingPlates = Integer.parseInt(existingParts[0]);
//                int existingBoxes = Integer.parseInt(existingParts[1]);
//                int newPlates = Integer.parseInt(newParts[0]);
//                int newBoxes = Integer.parseInt(newParts[1]);
//
//                // 累加
//                int totalPlates = existingPlates + newPlates;
//                int totalBoxes = existingBoxes + newBoxes;
//
//                return totalPlates + "/" + totalBoxes;
//            } else {
//                return existing + "+" + newValue;
//            }
//        } catch (NumberFormatException e) {
//            // 解析失败，直接拼接
//            return existing + "+" + newValue;
//        }
//    }
//    // 移库库位数量相减
//    private String subStringNumbers(String existing, String newvalue){
//        if(existing == null || existing.trim().isEmpty()){
//            throw  new RuntimeException("板箱数不能为空");
//        }
//        if (newvalue == null || newvalue.trim().isEmpty()) {
//            throw  new RuntimeException("板箱数不能为空");
//        }
//        String[] existParts = existing.split("/");
//        String[] newParts = newvalue.split("/");
//        try{
//            if(existParts.length == 2 && newParts.length == 2) {
//                int existPlates = Integer.parseInt(existParts[0]);
//                int existBoxes = Integer.parseInt(existParts[1]);
//                int newPlates = Integer.parseInt(newParts[0]);
//                int newBoxes = Integer.parseInt(newParts[1]);
//
//                if (existPlates > newPlates && existBoxes > newBoxes) {
//                    int totalPlates = existPlates - newPlates;
//                    int totalBoxes = existBoxes - newBoxes;
//                    return totalPlates + "/" + totalBoxes;
//                } else if (existPlates == newPlates && existBoxes == newBoxes) {
//                    return "0/0";
//                } else {
//                    throw new RuntimeException("移库数量超过原库位数量");
//                }
//            }else{
//                throw new RuntimeException("数据格式不正确");
//            }
//        }catch(RuntimeException e){
//            throw new RuntimeException("移库数量超过原库位数量");
//        }
//
//    }
//    //相同库位叠加方法
//    private int updateStorage(Storage existing, Storage newData) {
//       return 1;
//
//    }
//    //查询库位订单,移库用
//    public List<Storage> checkStorage(Storage storage) {
//        String sql = "select * from storage_table where orders = ?";
//        return jdbcTemplate.query(sql, new Object[]{storage.getOrders()},
//            (rs, rowNum) -> {
//                Storage s = new Storage();
//                s.setOrders(rs.getString("orders"));
//                s.setStorage1(rs.getString("storage1"));
//                s.setNumber1(rs.getString("number1"));
//
//                return s;
//            });
//    }

//    //库存为0，设置为空
//    public int setNull(Storage storage){
//        return 1;
//
//    }
//订单加急
//public int setUrgent(List<Storage> storageList){
//    String sql = "UPDATE storage_table_2 SET urgent = 'true' WHERE orders = ?";
//    int[] results = jdbcTemplate.batchUpdate(sql,new org.springframework.jdbc.core.BatchPreparedStatementSetter(){
//        @Override
//        public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//            Storage storage = storageList.get(i);
//            ps.setString(1, storage.getOrders());
//        }
//        @Override
//        public int getBatchSize() {
//            return storageList.size();
//        }
//    });
//    int succees = 0;
//    for(int result : results){
//        if( result > 0){
//            succees++;
//        }
//    }
//    return succees;
//
//};



//派单操作


//    //改变规模
//    public int setSize(List<Storage> storagelist,String size) {
//
//        String sql = "UPDATE storage_table_2 SET size = ? WHERE orders = ? ";
//
//
//        // 使用批量更新
//        int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//            @Override
//            public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                Storage storage = storagelist.get(i);
//                ps.setString(1, size);
//                ps.setString(2, storage.getOrders());
//            }
//
//            @Override
//            public int getBatchSize() {
//                return storagelist.size();
//            }
//        });
//
//        // 返回成功更新的记录数
//        int successCount = 0;
//        for (int result : results) {
//            if (result > 0) {
//                successCount++;
//            }
//        }
//        System.out.println("批量派单完成，成功更新: " + successCount + " 条记录");
//        return successCount;
//    }
//
//
//    //拣货完成
//    public int jhComplete(List<Storage> storagelist) {
//
//        String sql = "UPDATE storage_table_2 SET status = ? WHERE orders = ?" + " AND status = '拣货未完成' ";
//        try{
//            // 使用批量更新
//            int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//                @Override
//                public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                    Storage storage = storagelist.get(i);
//                    ps.setString(1, "拣货已完成");
//                    ps.setString(2, storage.getOrders());
//                }
//                @Override
//                public int getBatchSize() {
//                    return storagelist.size();
//                }
//            });
//            // 返回成功更新的记录数
//            int successCount = 0;
//            for (int result : results) {
//                if (result > 0) {
//                    successCount++;
//                }
//            }
//            System.out.println("批量完成，成功更新: " + successCount + " 条记录");
//            return successCount;
//        }catch (RuntimeException e){
//            throw new RuntimeException("是否到压包环节");
//        }
//
//    }
//    //质检派单
//    public int toQc(List<Storage> storagelist,String dispatcher) {
//
//        String sql = "UPDATE storage_table_2 SET status = ? WHERE orders = ? AND (status = '拣货已完成' OR status = '质检-自有' OR status = '质检-佰新')";
//
//
//        // 使用批量更新
//        int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//            @Override
//            public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                Storage storage = storagelist.get(i);
//                ps.setString(1, dispatcher);
//                ps.setString(2, storage.getOrders());
//            }
//
//            @Override
//            public int getBatchSize() {
//                return storagelist.size();
//            }
//        });
//
//        // 返回成功更新的记录数
//        int successCount = 0;
//        for (int result : results) {
//            if (result > 0) {
//                successCount++;
//            }
//        }
//        System.out.println("批量派单完成，成功更新: " + successCount + " 条记录");
//        return successCount;
//    }
//    //质检完成
//    public int  qcComplete(List<Storage> storagelist) {
//
//        String sql = "UPDATE storage_table_2 SET status = ?  WHERE orders = ? AND (status = '质检-佰新' OR status = '质检-自有')";
//        try{
//            int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//                @Override
//                public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                    Storage storage = storagelist.get(i);
//                    ps.setString(1, "待压包");
//                    ps.setString(2, storage.getOrders());
//                }
//
//                @Override
//                public int getBatchSize() {
//                    return storagelist.size();
//                }
//            });
//            // 返回成功更新的记录数
//            int successCount = 0;
//            for (int result : results) {
//                if (result > 0) {
//                    successCount++;
//                }
//            }
//            System.out.println("批量完成，成功更新: " + successCount + " 条记录");
//            return successCount;
//        }catch (Exception e){
//            throw  new RuntimeException(e.getMessage());
//        }
//        // 使用批量更新
//
//    }
//    //压包派单
//    public int  toZip(List<Storage> storagelist) {
//
//        String sql = "UPDATE storage_table_2 SET status = ? WHERE orders = ? AND status = '待压包'";
//        try{
//            // 使用批量更新
//            int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//                @Override
//                public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                    Storage storage = storagelist.get(i);
//                    ps.setString(1, "压包中");
//                    ps.setString(2, storage.getOrders());
//                }
//
//                @Override
//                public int getBatchSize() {
//                    return storagelist.size();
//                }
//            });
//            // 返回成功更新的记录数
//            int successCount = 0;
//            for (int result : results) {
//                if (result > 0) {
//                    successCount++;
//                }
//            }
//            System.out.println("批量完成，成功更新: " + successCount + " 条记录");
//            return successCount;
//        } catch (RuntimeException e) {
//            throw new RuntimeException(e);
//        }
//
//    }
//    //压包完成
//    public int zipComplete(List<Storage> storagelist) {
//
//        String sql = "UPDATE storage_table_2 SET status = ? WHERE orders = ?" + " AND status = '压包中' ";
//        try{
//            // 使用批量更新
//            int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//                @Override
//                public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                    Storage storage = storagelist.get(i);
//                    ps.setString(1, "待打包");
//                    ps.setString(2, storage.getOrders());
//                }
//                @Override
//                public int getBatchSize() {
//                    return storagelist.size();
//                }
//            });
//            // 返回成功更新的记录数
//            int successCount = 0;
//            for (int result : results) {
//                if (result > 0) {
//                    successCount++;
//                }
//            }
//            System.out.println("批量完成，成功更新: " + successCount + " 条记录");
//            return successCount;
//        }catch (RuntimeException e){
//            throw new RuntimeException("是否到压包环节");
//        }
//
//    }
//
//    //打包派单
//    public int toPackage(List<Storage> storagelist) {
//
//        String sql = "UPDATE storage_table_2 SET status = ? WHERE orders = ?" + " AND status = '待打包' ";
//
//            // 使用批量更新
//            int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//                @Override
//                public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                    Storage storage = storagelist.get(i);
//                    ps.setString(1, "打包中");
//                    ps.setString(2, storage.getOrders());
//                }
//
//                @Override
//                public int getBatchSize() {
//                    return storagelist.size();
//                }
//            });
//            // 返回成功更新的记录数
//            int successCount = 0;
//            for (int result : results) {
//                if (result > 0) {
//                    successCount++;
//                }
//            }
//            System.out.println("批量完成，成功更新: " + successCount + " 条记录");
//            return successCount;
//
//    }
//    //打包完成
//    public int packComplete(List<Storage> storagelist) {
//
//        String sql = "UPDATE storage_table_2 SET status = ? WHERE orders = ?" + " AND status = '打包中' ";
//
//        // 使用批量更新
//        int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//            @Override
//            public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                Storage storage = storagelist.get(i);
//                ps.setString(1, "待发货");
//                ps.setString(2, storage.getOrders());
//            }
//
//            @Override
//            public int getBatchSize() {
//                return storagelist.size();
//            }
//        });
//
//        // 返回成功更新的记录数
//        int successCount = 0;
//        for (int result : results) {
//            if (result > 0) {
//                successCount++;
//            }
//        }
//        System.out.println("批量完成，成功更新: " + successCount + " 条记录");
//        return successCount;
//    }
//    //发货
//    public int outstock(List<Storage> storagelist) {
//
//        String sql = "UPDATE storage_table_2 SET disable = ? WHERE orders = ?" + " AND status = '待发货' ";
//
//        // 使用批量更新
//        int[] results = jdbcTemplate.batchUpdate(sql, new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
//            @Override
//            public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
//                Storage storage = storagelist.get(i);
//                ps.setString(1, "结单");
//                ps.setString(2, storage.getOrders());
//            }
//
//            @Override
//            public int getBatchSize() {
//                return storagelist.size();
//            }
//        });
//
//        // 返回成功更新的记录数
//        int successCount = 0;
//        for (int result : results) {
//            if (result > 0) {
//                successCount++;
//            }
//        }
//        System.out.println("批量完成，成功更新: " + successCount + " 条记录");
//        return successCount;
//    }
}
