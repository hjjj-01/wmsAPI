package org.example.repository;

import org.example.model.Orders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class YearRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    public int hcAddUser(Orders orders){
        String sql = "insert into hc_yearuser_table (person,createTime,complete) values (?,?,?)";
        try{
            return jdbcTemplate.update(
                    sql,
                    orders.getPerson(),
                    orders.getCreateTime(),
                    "否"
            );
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    public int pdAddUser(Orders orders){
        String sql = "insert into pd_yearuser_table (person,createTime,complete) values (?,?,?)";
        try{
            return jdbcTemplate.update(
                    sql,
                    orders.getPerson(),
                    orders.getCreateTime(),
                    "否"
            );
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }
    }
    public List<Orders> hcGetUser(){
        String sql = "select * from hc_yearuser_table where complete = '否'";
        try{
            List<Orders> list = jdbcTemplate.query(sql,(rs,row)->{
                    Orders orders1 = new Orders();
                    orders1.setPerson(rs.getString("person"));
                    orders1.setCreateTime(rs.getString("createTime"));
                    return orders1;
            });
            return list;
        }catch (Exception e){
            e.printStackTrace();
            return new ArrayList<>();
        }

    }
    public List<Orders> pdGetUser(){
        String sql = "select * from pd_yearuser_table where complete = '否'";
        try{
            List<Orders> list = jdbcTemplate.query(sql,(rs,row)->{
                Orders orders1 = new Orders();
                orders1.setPerson(rs.getString("person"));
                orders1.setCreateTime(rs.getString("createTime"));
                return orders1;
            });
            return list;
        }catch (Exception e){
            e.printStackTrace();
            return new ArrayList<>();
        }

    }
    public List<Orders> getBadUsers(){
        String sql = "select * from pd_baduser_view where complete = '否'";
        try{
            List<Orders> list = jdbcTemplate.query(sql,(rs,row)->{
                Orders orders1 = new Orders();
                orders1.setPerson(rs.getString("person"));
                return orders1;
            });
            return list;
        }catch (Exception e){
            e.printStackTrace();
            return new ArrayList<>();
        }

    }
    public int GoodComplete(Orders orders){
        String sql = "update pd_yearuser_table set complete = '是' where person = ?";
        try{
            return jdbcTemplate.update(sql,orders.getPerson());
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    public int BadComplete(Orders orders){
        String sql = "update pd_baduser_table set complete = '是' where person = ?";
        try{
            return jdbcTemplate.update(sql,orders.getPerson());
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    public int GoodsComplete(Orders orders){
        StringBuilder sql = new StringBuilder("update pd_yearuser_table set complete = '是' where 1=1");
        String insertSql = "insert into pd_reward_table (person,createTime) values (?,?)";

        List<Object> params = new ArrayList<>();
        if(orders.getPerson() !=null && !orders.getPerson().isEmpty()){
            String[] ListPersons = orders.getPerson().split(",");
            if(ListPersons.length > 0) {
                // 构建IN子句
                StringBuilder inClause = new StringBuilder(" and person in (");
                for (int i = 0; i < ListPersons.length; i++) {
                    inClause.append("?");
                    if (i < ListPersons.length - 1) {
                        inClause.append(",");
                    }
                    params.add(ListPersons[i].trim());
                }

                inClause.append(")");
                sql.append(inClause.toString());
            }
        }
        try{
            jdbcTemplate.update(insertSql,orders.getPerson(),orders.getCreateTime());
            return jdbcTemplate.update(sql.toString(),params.toArray());
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    public int hc_setUser(Orders orders){
        StringBuilder sql = new StringBuilder("update hc_yearuser_table set complete = '是' where 1=1");
        List<Object> params = new ArrayList<>();
        if(orders.getPerson() !=null && !orders.getPerson().isEmpty()){
            String[] ListPersons = orders.getPerson().split(",");
            if(ListPersons.length > 0) {
                // 构建IN子句
                StringBuilder inClause = new StringBuilder(" and person in (");
                for (int i = 0; i < ListPersons.length; i++) {
                    inClause.append("?");
                    if (i < ListPersons.length - 1) {
                        inClause.append(",");
                    }
                    params.add(ListPersons[i].trim());
                }

                inClause.append(")");
                sql.append(inClause.toString());
            }
        }
        try{
            return jdbcTemplate.update(sql.toString(),params.toArray());
        }catch (Exception e){
            e.printStackTrace();
            return 0;
        }

    }
    public int resetBig(){
        String sql = "update pd_yearuser_table set complete = '否'";
        try{
            return jdbcTemplate.update(sql);
        }catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
    public int resetBigBad(){
        String sql = "update pd_baduser_table set complete = '否'";
        try{
            return jdbcTemplate.update(sql);
        }catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
    public int delBigUser(){
        String sql = "delete from pd_yearuser_table";
        try{
            return jdbcTemplate.update(sql);
        }catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
    public int HCresetBig(){
        String sql = "update hc_yearuser_table set complete = '否'";
        try{
            return jdbcTemplate.update(sql);
        }catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
    public int HCdelBigUser(){
        String sql = "delete from hc_yearuser_table";
        try{
            return jdbcTemplate.update(sql);
        }catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
    public int selectUser(Orders orders) {
        String sql = "select count(*) from pd_yearuser_table where person = ?";
        try {
            // queryForObject用于查询单行单列的结果
            return jdbcTemplate.queryForObject(sql, Integer.class, orders.getPerson());
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
    public List<Orders> getProgramList(){
        String sql = "select * from year_program_table";
        try {
            // queryForObject用于查询单行单列的结果
            return jdbcTemplate.query(sql,(rs,row)->{
                Orders order = new Orders();
                order.setProgramName(rs.getString("program_name"));
                return order;
            });
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    public int voteSet(Orders orders){
        String insertSql = "insert into year_program_num_table (program_name,createTime) values (?,?)";
        return jdbcTemplate.update(insertSql,orders.getProgramName(),orders.getCreateTime());
    }

    public List<Orders> getProgramAllnum(){
        String sql = "select * from year_program_allnum_view";
        return jdbcTemplate.query(sql,(rs,row)->{
            Orders order = new Orders();
            order.setProgramName(rs.getString("program_name"));
            order.setAllNum(rs.getInt("allNum"));
            return order;
        });
    }


}
