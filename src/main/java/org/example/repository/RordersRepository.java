package org.example.repository;

import org.example.model.Orders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class RordersRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    public int addOrders(Orders orders){
        String sql = "insert into repair_table (sku, productNum ,createTime,cstyle,remark,orderStatus) values (?,?,?,?,?,?)";
        try{
            return jdbcTemplate.update(
                    sql,
                    orders.getSku(),
                    orders.getProductNum(),
                    orders.getCreateTime(),
                    orders.getCstyle(),
                    orders.getRemark(),
                    orders.getOrderStatus()
            );
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    //查询任务
    public List<Orders> checkLogs(Orders orders){
        StringBuilder sql = new StringBuilder("select * from repair_sku_view where 1=1 ");
        List<Object> params = new ArrayList<>();
        try{
           if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()
                   && orders.getStatusTime() != null && !orders.getStatusTime().isEmpty()){
               sql.append("and createTime between ? and  ? ");
               params.add(orders.getCreateTime());
               params.add(orders.getStatusTime());

           }
           if(orders.getSku() != null && !orders.getSku().isEmpty()){
               sql.append("and sku = ? ");
               params.add(orders.getSku());
           }
           if(orders.getOrderStatus() != null && !orders.getOrderStatus().isEmpty()){
               sql.append("and orderStatus = ? ");
               params.add(orders.getOrderStatus());
           }
            return jdbcTemplate.query(sql.toString(),
                    (rs, rowNum) -> {
                        Orders orders1 = new Orders();
                        orders1.setSku(rs.getString("sku"));
                        orders1.setProductNum(rs.getLong("productNum"));
                        orders1.setCreateTime(rs.getString("createTime"));
                        orders1.setCstyle(rs.getString("cstyle"));
                        orders1.setRemark(rs.getString("remark"));
                        orders1.setOrderStatus(rs.getString("orderStatus"));
                        orders1.setShopName(rs.getString("shop_name"));
                        return orders1;
                    },params.toArray());


        }catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }
//    //查询缺货商品
//    public List<Orders> getLackGoods(){
//        String sql = "select * from btoc_lack_view";
//        try{
//            return jdbcTemplate.query(sql,(rs, rowNum) -> {
//                Orders orders = new Orders();
//                orders.setSku(rs.getString("sku"));
//                orders.setProductNum(rs.getLong("productNum"));
//                orders.setCommitNum(rs.getLong("commitNum"));
//                orders.setCreateTime(rs.getString("createTime"));
//                orders.setPersonJH(rs.getString("personJH"));
//                orders.setComplete(rs.getString("complete"));
//                orders.setCstyle(rs.getString("cstyle"));
//                return orders;
//            });
//        }catch (Exception e){
//            e.printStackTrace();
//            return null;
//        }
//
//    }
//    //查询完成订单
//    public List<Orders> checkOrdersComplete(Orders orders){
//        String sql = "select * from btoc_table where (complete = '已完成' or complete = '缺货') and personJH = ? ORDER BY statusTime desc";
//        try{
//           return jdbcTemplate.query(sql,(rs, rowNum) -> {
//                Orders orders1 = new Orders();
//                orders1.setBtocId(rs.getLong("btoc_id"));
//                orders1.setSku(rs.getString("sku"));
//                orders1.setStorage(rs.getString("storage"));
//                orders1.setProductNum(rs.getLong("productNum"));
//                orders1.setCreateTime(rs.getString("createTime"));
//                orders1.setPerson(rs.getString("person"));
//                orders1.setPersonJH(rs.getString("personJH"));
//                orders1.setComplete(rs.getString("complete"));
//                orders1.setCstyle(rs.getString("cstyle"));
//                return orders1;}
//            ,orders.getPersonJH());
//
//
//        }catch (Exception e){
//            e.printStackTrace();
//            return null;
//        }
//    }
//    //查询拣货日志
//    public List<Orders> getJhLog(Orders orders){
//        String sql = "select * from jh_logs_view";
//        try{
//            return jdbcTemplate.query(sql,(rs, rowNum) -> {
//                Orders orders1 = new Orders();
//                orders1.setSku(rs.getString("sku"));
//                orders1.setStorage(rs.getString("storage"));
//                orders1.setProductNum(rs.getLong("productNum"));
//                orders1.setStatusTime(rs.getString("statusTime"));
//                orders1.setPersonJH(rs.getString("personJH"));
//                orders1.setCstyle(rs.getString("cstyle"));
//                return orders1;
//            });
//        }catch (Exception e){
//            e.printStackTrace();
//            return null;
//        }
//    }
//    //库位查询
//    public List<Orders> checkSkuStorage(Orders orders){
//        String sql = "select * from sku_storage_table where sku = ?";
//        try{
//            return jdbcTemplate.query(sql,(rs, rowNum) -> {
//                Orders orders1 = new Orders();
//                orders1.setSku(rs.getString("sku"));
//                orders1.setStorage(rs.getString("storage"));
//                return orders1;
//            },orders.getSku());
//        }catch (Exception e){
//            e.printStackTrace();
//            return null;
//        }
//
//    }
//    //更新订单状态-拣货人员取单
//    public int getOrders(Orders orders){
//        // 打印接收到的参数以调试
//
//        String sql = "update btoc_table set complete = ?,personJH = ?,statusTime = ? where btoc_id = ?  ";
//        try{
//            return jdbcTemplate.update(
//                    sql,
//                    orders.getComplete(),
//                    orders.getPersonJH(),
//                    orders.getStatusTime(),
//                    orders.getBtocId()
//            );
//        }catch (Exception e){
//            e.printStackTrace();
//            return 0;
//        }
//    }
//    //查询拣货数量
//    public int getCommitNum(Orders orders){
//        String selectsql = "select * from btoc_jh_view where btoc_id = ?";
//        try{
//            Orders existlogs =  jdbcTemplate.queryForObject(
//                    selectsql,
//                    new Object[]{orders.getBtocId()}, (rs, rowNum) -> {
//                        Orders orders1 = new Orders();
//                        orders1.setBtocId(rs.getLong("btoc_id"));
//                        orders1.setProductNum(rs.getLong("productNum"));
//                        orders1.setCommitNum(rs.getLong("commitNum"));
//                        return orders1;
//                    }
//            );
//            if(existlogs.getCommitNum() == null){
//                existlogs.setCommitNum(0L);
//            }
//            return existlogs.getCommitNum().intValue();
//
//        }catch (Exception e){
//            e.printStackTrace();
//            return 0;
//        }
//    }
//    //提交拣货
//    public int commitjh(Orders orders){
//        String selectsql = "select * from btoc_jh_view where btoc_id = ?";
//        String insertsql = "insert into btoc_jh_table (btoc_id, sku, storage , productNum ,statusTime,personJH) values (?,?,?,?,?,?)";
//        String updatesql = "update btoc_table set complete = ? where btoc_id = ?";
//        try{
//            Orders existlogs =  jdbcTemplate.queryForObject(
//                    selectsql,
//                    new Object[]{orders.getBtocId()}, (rs, rowNum) -> {
//                        Orders orders1 = new Orders();
//                        orders1.setBtocId(rs.getLong("btoc_id"));
//                        orders1.setProductNum(rs.getLong("productNum"));
//                        orders1.setCommitNum(rs.getLong("commitNum"));
//                        return orders1;
//                    }
//            );
//            if(existlogs.getCommitNum() == null){
//                existlogs.setCommitNum(0L);
//            }
//            if(existlogs.getCommitNum()+orders.getProductNum() > existlogs.getProductNum()){
//                return 0;
//            }
//
//            if(existlogs.getCommitNum()+orders.getProductNum() == existlogs.getProductNum()){
//               jdbcTemplate.update(updatesql, "已完成",orders.getBtocId());
//
//            }
//            return jdbcTemplate.update(
//                    insertsql,
//                    orders.getBtocId(),
//                    orders.getSku(),
//                    orders.getStorage(),
//                    orders.getProductNum(),
//                    orders.getStatusTime(),
//                    orders.getPersonJH()
//            );
//
//        }catch (Exception e){
//            e.printStackTrace();
//            return 0;
//        }
//    }
//    //缺货
//    public int lackGoods(Orders orders){
//        String updatesql = "update btoc_table set complete = ? where btoc_id = ?";
//        try{
//            return jdbcTemplate.update(updatesql, "缺货",orders.getBtocId());
//        }catch (Exception e){
//            e.printStackTrace();
//            return 0;
//        }
//    }
}
