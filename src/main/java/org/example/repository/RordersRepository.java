package org.example.repository;

import org.example.model.Orders;
import org.example.model.SkuItem;
import org.example.service.BatchNoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class RordersRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private BatchNoService batchNoService;
    public int addOrders(Orders orders){
        String sql = "insert into repair_table (sku, productNum ,createTime,cstyle,remark,orderStatus,company_id,badReason) values (?,?,?,?,?,?,?,?)";
        try{
            return jdbcTemplate.update(
                    sql,
                    orders.getSku(),
                    orders.getProductNum(),
                    orders.getCreateTime(),
                    orders.getCstyle(),
                    orders.getRemark(),
                    orders.getOrderStatus(),
                    orders.getCompanyId(),
                    orders.getBadReason()
            );
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    public int HC_addOrders(Orders orders){
        String sql = "insert into hc_repair_table (sku, productNum ,createTime,cstyle,remark,orderStatus,company_id) values (?,?,?,?,?,?,?)";
        try{
            return jdbcTemplate.update(
                    sql,
                    orders.getSku(),
                    orders.getProductNum(),
                    orders.getCreateTime(),
                    orders.getCstyle(),
                    orders.getRemark(),
                    orders.getOrderStatus(),
                    orders.getCompanyId()
            );
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    public int YY_addOrders(Orders orders){
        String sql = "insert into yy_repair_table (sku, productNum ,createTime,cstyle,remark,orderStatus,company_id) values (?,?,?,?,?,?,?)";
        try{
            return jdbcTemplate.update(
                    sql,
                    orders.getSku(),
                    orders.getProductNum(),
                    orders.getCreateTime(),
                    orders.getCstyle(),
                    orders.getRemark(),
                    orders.getOrderStatus(),
                    orders.getCompanyId()
            );
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    //旧版本普达查询
    public Map<String,Object> checkLogs(Orders orders, Long offset, Long pageSize){
        Map<String,Object> result = new HashMap<>();
        StringBuilder sql = new StringBuilder("select * from repair_sku_view where 1=1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from repair_sku_view where 1=1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        try {
            // 拼接查询条件
            if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()
                    && orders.getStatusTime() != null && !orders.getStatusTime().isEmpty()){
                sql.append(" and createTime between ? and ? ");
                countSql.append(" and createTime between ? and ? ");
                params.add(orders.getCreateTime());
                params.add(orders.getStatusTime());
                countParams.add(orders.getCreateTime());
                countParams.add(orders.getStatusTime());
            }
            if(orders.getSku() != null && !orders.getSku().isEmpty()){
                sql.append(" and sku = ? ");
                countSql.append(" and sku = ? ");
                params.add(orders.getSku());
                countParams.add(orders.getSku());
            }
            if(orders.getOrderStatus() != null && !orders.getOrderStatus().isEmpty()){
                sql.append(" and orderStatus = ? ");
                countSql.append(" and orderStatus = ? ");
                params.add(orders.getOrderStatus());
                countParams.add(orders.getOrderStatus());
            }
            if(orders.getBadReason() != null && !orders.getBadReason().isEmpty()){
                sql.append(" and badReason = ? ");
                countSql.append(" and badReason = ? ");
                params.add(orders.getBadReason());
                countParams.add(orders.getBadReason());
            }

            // 排序 + 分页
            sql.append(" order by createTime desc limit ?, ? ");
            params.add(offset);
            params.add(pageSize);

            // 查询当前页数据
            List<Orders> list = jdbcTemplate.query(sql.toString(),
                    (rs, rowNum) -> {
                        Orders orders1 = new Orders();
                        orders1.setSku(rs.getString("sku"));
                        orders1.setProductNum(rs.getLong("productNum"));
                        orders1.setCreateTime(rs.getString("createTime"));
                        orders1.setCstyle(rs.getString("cstyle"));
                        orders1.setRemark(rs.getString("remark"));
                        orders1.setOrderStatus(rs.getString("orderStatus"));
                        orders1.setShopName(rs.getString("shop_name"));
                        orders1.setCompanyShort(rs.getString("company_short"));
                        orders1.setBadReason(rs.getString("badReason"));
                        return orders1;
                    }, params.toArray());

            // 查询总记录数
            Integer total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

            result.put("list", list);
            result.put("total", total == null ? 0 : total);
            return result;

        } catch (Exception e){
            e.printStackTrace();
            result.put("list", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
    }
    public Map<String,Object> YY_checkLogs(Orders orders, Long offset, Long pageSize){
        Map<String,Object> result = new HashMap<>();
        StringBuilder sql = new StringBuilder("select * from yy_repair_sku_view where 1=1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from yy_repair_sku_view where 1=1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        try {
            // 拼接查询条件
            if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()
                    && orders.getStatusTime() != null && !orders.getStatusTime().isEmpty()){
                sql.append(" and createTime between ? and ? ");
                countSql.append(" and createTime between ? and ? ");
                params.add(orders.getCreateTime());
                params.add(orders.getStatusTime());
                countParams.add(orders.getCreateTime());
                countParams.add(orders.getStatusTime());
            }
            if(orders.getSku() != null && !orders.getSku().isEmpty()){
                sql.append(" and sku = ? ");
                countSql.append(" and sku = ? ");
                params.add(orders.getSku());
                countParams.add(orders.getSku());
            }
            if(orders.getOrderStatus() != null && !orders.getOrderStatus().isEmpty()){
                sql.append(" and orderStatus = ? ");
                countSql.append(" and orderStatus = ? ");
                params.add(orders.getOrderStatus());
                countParams.add(orders.getOrderStatus());
            }
            if(orders.getBadReason() != null && !orders.getBadReason().isEmpty()){
                sql.append(" and badReason = ? ");
                countSql.append(" and badReason = ? ");
                params.add(orders.getBadReason());
                countParams.add(orders.getBadReason());
            }

            // 排序 + 分页
            sql.append(" order by createTime desc limit ?, ? ");
            params.add(offset);
            params.add(pageSize);

            // 查询当前页数据
            List<Orders> list = jdbcTemplate.query(sql.toString(),
                    (rs, rowNum) -> {
                        Orders orders1 = new Orders();
                        orders1.setSku(rs.getString("sku"));
                        orders1.setProductNum(rs.getLong("productNum"));
                        orders1.setCreateTime(rs.getString("createTime"));
                        orders1.setCstyle(rs.getString("cstyle"));
                        orders1.setRemark(rs.getString("remark"));
                        orders1.setOrderStatus(rs.getString("orderStatus"));
                        orders1.setShopName(rs.getString("shop_name"));
                        orders1.setCompanyShort(rs.getString("company_short"));
                        orders1.setBadReason(rs.getString("badReason"));
                        return orders1;
                    }, params.toArray());

            // 查询总记录数
            Integer total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

            result.put("list", list);
            result.put("total", total == null ? 0 : total);
            return result;

        } catch (Exception e){
            e.printStackTrace();
            result.put("list", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
    }
    //好春查询
    public Map<String,Object> HC_checkLogs(Orders orders, Long offset, Long pageSize){
        Map<String,Object> result = new HashMap<>();
        StringBuilder sql = new StringBuilder("select * from hc_repair_sku_view where 1=1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from hc_repair_sku_view where 1=1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        try {
            // 拼接查询条件
            if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()
                    && orders.getStatusTime() != null && !orders.getStatusTime().isEmpty()){
                sql.append(" and createTime between ? and ? ");
                countSql.append(" and createTime between ? and ? ");
                params.add(orders.getCreateTime());
                params.add(orders.getStatusTime());
                countParams.add(orders.getCreateTime());
                countParams.add(orders.getStatusTime());
            }
            if(orders.getSku() != null && !orders.getSku().isEmpty()){
                sql.append(" and sku = ? ");
                countSql.append(" and sku = ? ");
                params.add(orders.getSku());
                countParams.add(orders.getSku());
            }
            if(orders.getOrderStatus() != null && !orders.getOrderStatus().isEmpty()){
                sql.append(" and orderStatus = ? ");
                countSql.append(" and orderStatus = ? ");
                params.add(orders.getOrderStatus());
                countParams.add(orders.getOrderStatus());
            }

            // 排序 + 分页
            sql.append(" order by createTime desc limit ?, ? ");
            params.add(offset);
            params.add(pageSize);

            // 查询当前页数据
            List<Orders> list = jdbcTemplate.query(sql.toString(),
                    (rs, rowNum) -> {
                        Orders orders1 = new Orders();
                        orders1.setSku(rs.getString("sku"));
                        orders1.setProductNum(rs.getLong("productNum"));
                        orders1.setCreateTime(rs.getString("createTime"));
                        orders1.setCstyle(rs.getString("cstyle"));
                        orders1.setRemark(rs.getString("remark"));
                        orders1.setOrderStatus(rs.getString("orderStatus"));
                        orders1.setShopName(rs.getString("shop_name"));
                        orders1.setCompanyShort(rs.getString("company_short"));
                        return orders1;
                    }, params.toArray());

            // 查询总记录数
            Integer total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

            result.put("list", list);
            result.put("total", total == null ? 0 : total);
            return result;

        } catch (Exception e){
            e.printStackTrace();
            result.put("list", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
    }


//    插入多货&不良数据&短出数据
    @Transactional
    public String QCCommit(Orders orders,String status) {
        String orders_id = batchNoService.generateBatchNo();

        try {
            if(status.equals("more")){
                // 1. 插入主表 (批次信息)
                String mainSql = "INSERT INTO repair_more_table (orderNo, person, createTime, complete,commitType,allNum) VALUES (?, ?, ?, ?,?,?)";
                jdbcTemplate.update(mainSql, orders_id, orders.getPerson(), orders.getCreateTime(), "0",orders.getCommitType(),orders.getAllNum());

                String itemSql_qc = "INSERT INTO repair_more_work_qc_table (orderNo, sku, commitNum,complete) VALUES (?, ?, ?,?)";
                String itemSql_dh = "INSERT INTO repair_more_work_db_table (orderNo, sku, commitNum,complete) VALUES (?, ?, ?,?)";

                List<Object[]> batchArgs = new ArrayList<>();
                //  批量插入
                for (SkuItem skuItem : orders.getSkuItems()) {
                    for (int i = 0; i < skuItem.getCommitNum(); i++) {
                        batchArgs.add(new Object[]{orders_id, skuItem.getSku(), "1","0"});
                    }
                }
                if(orders.getCommitType().equals("QCDH")){
                    jdbcTemplate.batchUpdate(itemSql_qc, batchArgs);
                }else if (orders.getCommitType().equals("DBDH") || orders.getCommitType().equals("DBDC")){
                    jdbcTemplate.batchUpdate(itemSql_dh, batchArgs);
                }

                return orders_id;
            }else if(status.equals("bad")){
                String mainSql = "INSERT INTO repair_bad_table (orderNo, person, createTime, complete) VALUES (?, ?, ?, ?)";
                jdbcTemplate.update(mainSql, orders_id, orders.getPerson(), orders.getCreateTime(), "0");

                String itemSql = "INSERT INTO repair_bad_work_table (orderNo, sku, commitNum , complete ) VALUES (?, ?, ?, ?)";
                List<Object[]> batchArgs = new ArrayList<>();

                for (SkuItem skuItem : orders.getSkuItems()) {
                    for (int i = 0; i < skuItem.getCommitNum(); i++) {
                        batchArgs.add(new Object[]{orders_id, skuItem.getSku(), "1","0"});
                    }
                }

                jdbcTemplate.batchUpdate(itemSql, batchArgs);

                return orders_id;
            }else{
                return null;
            }

        } catch (Exception e) {
            e.printStackTrace();
            // 在 @Transactional 下，抛出异常会自动回滚
            throw new RuntimeException("数据库写入失败");
        }
    }

//    查询多货表
    public Map<String,Object> checkMoreList(Orders orders, Long offset, Long pageSize){
        Map<String,Object> result = new HashMap<>();
        //一个查记录，一个查总数
        StringBuilder sql = new StringBuilder("select * from repair_more_table where 1=1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from repair_more_table where 1=1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        try {
            // 拼接查询条件
            if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()
                    && orders.getStatusTime() != null && !orders.getStatusTime().isEmpty()){
                sql.append(" and createTime between ? and ? ");
                countSql.append(" and createTime between ? and ? ");
                params.add(orders.getCreateTime());
                params.add(orders.getStatusTime());
                countParams.add(orders.getCreateTime());
                countParams.add(orders.getStatusTime());
            }
            if(orders.getOrderNo() != null && !orders.getOrderNo().isEmpty()){
                sql.append(" and orderNo = ? ");
                countSql.append(" and orderNo = ? ");
                params.add(orders.getOrderNo());
                countParams.add(orders.getOrderNo());
            }

            if(orders.getCommitType() != null && !orders.getCommitType().isEmpty()){
                sql.append(" and commitType = ? ");
                countSql.append(" and commitType = ? ");
                params.add(orders.getCommitType());
                countParams.add(orders.getCommitType());
            }

            if(orders.getComplete() != null && !orders.getComplete().isEmpty() && !orders.getComplete().equals("0")){
                sql.append(" and complete = '0' ");
                countSql.append(" and complete = '0' ");
            }else{
                sql.append(" and complete = '1' ");
                countSql.append(" and complete = '1' ");

            }
            sql.append("and allNum > 0");
            countSql.append("and allNum > 0");


            // 排序 + 分页
            sql.append(" order by createTime desc limit ?, ? ");
            params.add(offset);
            params.add(pageSize);

            // 查询当前页数据
            List<Orders> list = jdbcTemplate.query(sql.toString(),
                    (rs, rowNum) -> {
                        Orders orders1 = new Orders();
                        orders1.setPerson(rs.getString("person"));
                        orders1.setOrderNo(rs.getString("orderNo"));
                        orders1.setCreateTime(rs.getString("createTime"));
                        orders1.setCommitType(rs.getString("commitType"));
                        orders1.setAllNum(rs.getInt("allNum"));
                        return orders1;
                    }, params.toArray());

            // 查询总记录数
            Integer total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

            result.put("list", list);
            result.put("total", total == null ? 0 : total);
            return result;

        } catch (Exception e){
            e.printStackTrace();
            result.put("list", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
    }
    public List<Orders> checkExportList(Orders orders){
        StringBuilder sql = new StringBuilder("select * from repair_more_view where 1=1 ");
        List<Object> params = new ArrayList<>();

        try {
            // 拼接查询条件
            if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()
                    && orders.getStatusTime() != null && !orders.getStatusTime().isEmpty()){
                sql.append(" and createTime between ? and ? ");
                params.add(orders.getCreateTime());
                params.add(orders.getStatusTime());
            }


            if(orders.getComplete() != null && !orders.getComplete().isEmpty() && !orders.getComplete().equals("0")){
                sql.append(" and complete = '0' ");

            }else{
                sql.append(" and complete = '1' ");
            }
            sql.append("and allNum > 0");

            // 查询当前页数据
            return jdbcTemplate.query(sql.toString(),
                    (rs, rowNum) -> {
                        Orders orders1 = new Orders();
                        orders1.setPerson(rs.getString("person"));
                        orders1.setOrderNo(rs.getString("orderNo"));
                        orders1.setCreateTime(rs.getString("createTime"));
                        orders1.setSku(rs.getString("sku"));
                        orders1.setCommitNum(rs.getLong("commitNum"));
                        return orders1;
                    }, params.toArray());


        } catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }
//    查询多货详情
    public List<Orders> checkMoreDetail(Orders orders){
        String DBsql = "select * from repair_more_work_db_table where orderNo = ? and complete = '0' ";
        String QCsql = "select * from repair_more_work_qc_table where orderNo = ? and complete = '0'";
        try {
            if(orders.getCommitType().equals("打包") || orders.getCommitType().equals("短出")){
                return jdbcTemplate.query(DBsql, new Object[]{orders.getOrderNo()},(rs, rowNum) -> {
                     Orders orders1 = new Orders();
                     orders1.setOrderNo(rs.getString("orderNo"));
                     orders1.setSku(rs.getString("sku"));
                     orders1.setCommitNum(rs.getLong("commitNum"));
                     return orders1;
                });
            }else if(orders.getCommitType().equals("质检")){
                return jdbcTemplate.query(QCsql, new Object[]{orders.getOrderNo()},(rs, rowNum) -> {
                    Orders orders1 = new Orders();
                    orders1.setSku(rs.getString("sku"));
                    orders1.setCommitNum(rs.getLong("commitNum"));
                    return orders1;
                });
            }else{
                throw new RuntimeException("参数错误");
            }

        } catch (Exception e){
            e.printStackTrace();
            return null;
        }


    }
//    批量更新多货完成状态
    @Transactional
    public Integer completeMore(List<Orders> orderslist){
        String sql = "update repair_more_table set complete = '1' where orderNo = ? ";
        try {
            List<Object[]> batchArgs = new ArrayList<>();
            for (Orders orders : orderslist) {
                batchArgs.add(new Object[]{orders.getOrderNo()});
            }
            jdbcTemplate.batchUpdate(sql, batchArgs);

            return 1;
        } catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
//    多货禁用SKU
    @Transactional
    public int completeDelMore(Orders orders){
        String Moresql = "update repair_more_table set allNum = ? where orderNo = ? ";
        String QCsql = "update repair_more_work_qc_table set complete = '1' where orderNo = ? and sku = ? and complete = '0' limit  1";
        String DBsql = "update repair_more_work_db_table set complete = '1' where orderNo = ? and sku = ? and complete = '0' limit  1";

        try {
            if(orders.getCommitType().equals("打包")){
                jdbcTemplate.update(DBsql, orders.getOrderNo(), orders.getSku());
            }else{
                jdbcTemplate.update(QCsql, orders.getOrderNo(), orders.getSku());
            }
            jdbcTemplate.update(Moresql, orders.getAllNum()-1, orders.getOrderNo());
            return 1;
        } catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    //查询多货视图
    public List<Orders> checkMoreDbView(Orders orders){
        String sql = "select * from repair_more_db_view where sku = ? and createTime > ? and complete = '0' and allNum > 0";
        try {
            return jdbcTemplate.query(sql, new Object[]{orders.getSku(),orders.getCreateTime()},(rs, rowNum) -> {
                Orders orders1 = new Orders();
                orders1.setOrderNo(rs.getString("orderNo"));
                orders1.setSku(rs.getString("sku"));
                orders1.setPerson(rs.getString("person"));
                orders1.setCommitNum(rs.getLong("commitNum"));
                orders1.setAllNum(rs.getInt("allNum"));
                return orders1;
            });
        } catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }
    public List<Orders> getRepairOrders(Orders orders){
        String sql = "select * from repair_bad_cannel_view where orderNo = ?";
        return jdbcTemplate.query(sql, new Object[]{orders.getOrderNo()},(rs, rowNum) -> {
            Orders orders1 = new Orders();
            orders1.setSku(rs.getString("sku"));
            orders1.setAllNum(rs.getInt("allNum"));
            orders1.setUncompleteNum(rs.getInt("uncompleteNum"));
            orders1.setIsrepairNum(rs.getInt("isrepairNum"));
            orders1.setUnrepairNum(rs.getInt("unrepairNum"));
            return orders1;

        });
    }
    public String commitBadOrders(Orders orders){

        String sql = "update repair_bad_work_table set complete = ?,orderStatus = ?,badReason = ?,remark = ? where orderNo = ? and sku = ? and complete = '0' limit 1";
        String sql2 = "update repair_bad_work_table set badorderNo = ?,complete = ? ,orderStatus = ?,badReason = ?,remark = ?,company_id = ? where orderNo = ? and sku = ? and complete = '0' limit 1";
        if(orders.getOrderStatus().equals("可修")){
            int result = jdbcTemplate.update(sql, "1", "可修", orders.getBadReason(), orders.getRemark(), orders.getOrderNo(), orders.getSku());
            if(result > 0){
                return "可修";
            }else{
                return null;
            }
        }{
            String badorderNo = batchNoService.badBatchNo();
            int result = jdbcTemplate.update(sql2, badorderNo,"2", "不可修", orders.getBadReason(), orders.getRemark(),orders.getCompanyId(), orders.getOrderNo(), orders.getSku());
            if(result>0){
                return badorderNo;
            }else{
                return null;
            }
        }
    }
    public int completeBadOrders(Orders orders){
        String sql = "update repair_bad_table set complete = '1',statusTime = ? where orderNo = ? ";
        return jdbcTemplate.update(sql, orders.getStatusTime(), orders.getOrderNo());
    }
    //查询不良报表
    public Map<String, Object> checkBadOrdersView(Orders orders, Long offset, Long pageSize){
        Map<String,Object> result = new HashMap<>();
        //一个查记录，一个查总数
        StringBuilder sql = new StringBuilder("select * from repair_bad_orderNo_view where 1=1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from repair_bad_orderNo_view where 1=1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        try {
            // 拼接查询条件
            if(orders.getCreateTime() != null && !orders.getCreateTime().isEmpty()
                    && orders.getStatusTime() != null && !orders.getStatusTime().isEmpty()){
                sql.append(" and statusTime between ? and ? ");
                countSql.append(" and statusTime between ? and ? ");
                params.add(orders.getCreateTime());
                params.add(orders.getStatusTime());
                countParams.add(orders.getCreateTime());
                countParams.add(orders.getStatusTime());
            }
            if(orders.getOrderNo() != null && !orders.getOrderNo().isEmpty()){
                sql.append(" and orderNo = ? ");
                countSql.append(" and orderNo = ? ");
                params.add(orders.getOrderNo());
                countParams.add(orders.getOrderNo());
            }

            if(orders.getOrderStatus() != null && !orders.getOrderStatus().isEmpty()){
                sql.append(" and orderStatus = ? ");
                countSql.append(" and orderStatus = ? ");
                params.add(orders.getOrderStatus());
                countParams.add(orders.getOrderStatus());
            }

            if(orders.getBadReason() != null && !orders.getBadReason().isEmpty()){
                sql.append(" and badReason = ? ");
                countSql.append(" and badReason = ? ");
                params.add(orders.getBadReason());
                countParams.add(orders.getBadReason());
            }

            if(orders.getBadorderNo() !=null && !orders.getBadorderNo().isEmpty()){
                sql.append(" and badorderNo = ? ");
                countSql.append(" and badorderNo = ? ");
                params.add(orders.getBadorderNo());
                countParams.add(orders.getBadorderNo());
            }

            sql.append(" and complete = '1' ");
            countSql.append(" and complete = '1' ");

            // 排序 + 分页
            sql.append(" order by statusTime desc limit ?, ? ");
            params.add(offset);
            params.add(pageSize);

            // 查询当前页数据
            List<Orders> list = jdbcTemplate.query(sql.toString(),
                    (rs, rowNum) -> {
                        Orders orders1 = new Orders();
                        orders1.setPerson(rs.getString("person"));
                        orders1.setOrderNo(rs.getString("orderNo"));
                        orders1.setBadorderNo(rs.getString("badorderNo"));
                        orders1.setSku(rs.getString("sku"));
                        orders1.setShopName(rs.getString("shop_name"));
                        orders1.setCommitNum(rs.getLong("commitNum"));
                        orders1.setCreateTime(rs.getString("createTime"));
                        orders1.setStatusTime(rs.getString("statusTime"));
                        orders1.setOrderStatus(rs.getString("orderStatus"));
                        orders1.setBadReason(rs.getString("badReason"));
                        orders1.setCompanyShort(rs.getString("company_short"));
                        orders1.setRemark(rs.getString("remark"));
                        return orders1;
                    }, params.toArray());

            // 查询总记录数
            Integer total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

            result.put("list", list);
            result.put("total", total == null ? 0 : total);
            return result;

        } catch (Exception e){
            e.printStackTrace();
            result.put("list", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
    }
}
