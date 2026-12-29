package org.example.repository;

import com.sun.org.apache.regexp.internal.RE;
import org.example.DTO.AccessorySupplierCandidate;
import org.example.DTO.PickingListDTO;
import org.example.model.*;
import org.example.service.BatchNoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.*;
import java.util.stream.Collectors;


@Repository

public class AccessoriesRepository {

    @Autowired

    private JdbcTemplate jdbcTemplate;

    @Autowired

    private BatchNoService batchNoService;

    @Autowired

    private  NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    /**
     * 时效开始时间的统一口径：优先「合同签订时间」plan_order_date，
     * 其次「排单时间」schedule_time，两者都没有（手工单）用 create_time。
     */
    private static final String TIMING_START = "COALESCE(plan_order_date, schedule_time, create_time)";

    public List<Accessories> searchName(String flName) {

        String sql = "SELECT * FROM fl_detail_table WHERE complete = 1 and fl_name LIKE CONCAT('%', ?, '%')";

        return jdbcTemplate.query(sql, new Object[]{flName}, ((rs, rowNum) -> {
            Accessories accessories = new Accessories();
            accessories.setFlAllName(rs.getString("fl_all_name"));
            accessories.setFlName(rs.getString("fl_name"));
            accessories.setFlType(rs.getString("fl_type"));
            accessories.setFlColor(rs.getString("fl_color"));
            accessories.setSupplier(rs.getString("supplier"));
            return accessories;
        }));

    }



    public String searchCode(String flName) {

        String sql = "SELECT fl_code FROM fl_detail_table WHERE fl_all_name = ? and complete = 1";

        List<Accessories> accessories =  jdbcTemplate.query(sql, new Object[]{flName}, ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setFlCode(rs.getString("fl_code"));
            return accessories1;
        }));

        return accessories.get(0).getFlCode();

    }

    public String codetoName(Accessories accessories){

        String sql = "SELECT fl_all_name FROM fl_detail_table WHERE fl_code = ?";

        List<Accessories> accessories1 =  jdbcTemplate.query(sql, new Object[]{accessories.getFlCode()}, ((rs, rowNum) -> {

            Accessories accessories2 = new Accessories();

            accessories2.setFlAllName(rs.getString("fl_all_name"));

            return accessories2;

        }));

        return accessories1.get(0).getFlAllName();

    }

    public List<Map<String, Object>> findActiveAccessories(Collection<String> codes) {
        if (codes.isEmpty()) return Collections.emptyList();
        return namedParameterJdbcTemplate.queryForList(
                "SELECT fl_code AS flCode, fl_all_name AS flAllName FROM fl_detail_table " +
                        "WHERE complete = 1 AND fl_code IN (:codes)",
                new MapSqlParameterSource("codes", codes));
    }

    /** 在库存或盘点结果写入前，锁定本次使用的有效辅料档案。 */
    public void requireActiveAccessories(Collection<String> codes) {
        if (codes.isEmpty()) return;
        Set<String> missing = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        missing.addAll(codes);
        namedParameterJdbcTemplate.queryForList(
                "SELECT fl_code FROM fl_detail_table WHERE complete = 1 AND fl_code IN (:codes) " +
                        "ORDER BY fl_code FOR UPDATE", new MapSqlParameterSource("codes", missing), String.class)
                .forEach(missing::remove);
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("辅料编码不存在或已停用：" + missing.iterator().next() + "，请刷新清单");
        }
    }

    /** 按 名称+颜色+规格 查询启用档案；来源单匹配时使用 FOR UPDATE 固定候选。 */
    public List<AccessorySupplierCandidate> findActiveAccessorySupplierCandidates(
            String flName, String flColor, String flType, boolean lockForUpdate) {
        String sql = "SELECT fl_code, fl_all_name, fl_name, fl_color, fl_type, supplier " +
                "FROM fl_detail_table " +
                "WHERE fl_name = ? AND fl_color = ? AND fl_type = ? AND complete = 1 " +
                "ORDER BY fl_code" + (lockForUpdate ? " FOR UPDATE" : "");
        return jdbcTemplate.query(sql, new Object[]{flName, flColor, flType}, (rs, rowNum) ->
                new AccessorySupplierCandidate(
                        rs.getString("fl_code"),
                        rs.getString("fl_all_name"),
                        rs.getString("supplier")));
    }

    /** PDA 标准重量维护：只查询启用中的辅料编码。 */
    public Accessories findActiveAccessoryStandardWeight(String flCode){
        List<Accessories> rows = jdbcTemplate.query(
                "SELECT fl_code, fl_all_name, standard_weight, standard_number, standard_user FROM fl_detail_table " +
                        "WHERE fl_code = ? AND complete = 1 LIMIT 1",
                new Object[]{flCode},
                (rs, rowNum) -> {
                    Accessories item = new Accessories();
                    item.setFlCode(rs.getString("fl_code"));
                    item.setFlAllName(rs.getString("fl_all_name"));
                    item.setStandardWeight(rs.getBigDecimal("standard_weight"));
                    int standardNumber = rs.getInt("standard_number");
                    item.setStandardNumber(rs.wasNull() ? null : standardNumber);
                    item.setStandardUser(rs.getString("standard_user"));
                    return item;
                });
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** PDA 标准重量维护：只允许更新启用中的辅料编码。 */
    public int updateActiveAccessoryStandardWeight(String flCode, BigDecimal standardWeight,
                                                   Integer standardNumber, String standardUser){
        return jdbcTemplate.update(
                "UPDATE fl_detail_table SET standard_weight = ?, standard_number = ?, standard_user = ? " +
                        "WHERE fl_code = ? AND complete = 1",
                standardWeight, standardNumber, standardUser, flCode);
    }

    /** 直接读取基础表，避免历史库存视图未包含 virtual_number。 */
    public List<Accessories> findWeightStocktakeInventory(String storageCode, Integer inventoryId,
                                                         String flCode, boolean lock){
        String sql = "SELECT i.fl_inventory_id, i.storage_code, i.fl_code, i.storage_number, " +
                "i.virtual_number, i.stocktake_weight, d.fl_all_name, d.fl_unit, d.standard_weight " +
                "FROM fl_inventory_table i INNER JOIN fl_detail_table d " +
                "ON d.fl_code = i.fl_code AND d.complete = 1 " +
                "WHERE i.storage_code = ? AND i.complete = 1";
        List<Object> params = new ArrayList<>();
        params.add(storageCode);
        if (inventoryId != null) {
            sql += " AND i.fl_inventory_id = ? AND i.fl_code = ?";
            params.add(inventoryId);
            params.add(flCode);
        }
        sql += " ORDER BY i.fl_code, i.fl_inventory_id";
        if (lock) sql += " FOR UPDATE";
        return jdbcTemplate.query(sql, params.toArray(), (rs, rowNum) -> {
            Accessories item = new Accessories();
            item.setId(rs.getInt("fl_inventory_id"));
            item.setStorageCode(rs.getString("storage_code"));
            item.setFlCode(rs.getString("fl_code"));
            item.setFlAllName(rs.getString("fl_all_name"));
            item.setFlUnit(rs.getString("fl_unit"));
            item.setStorageNumber(rs.getBigDecimal("storage_number"));
            item.setVirtualNumber(rs.getBigDecimal("virtual_number"));
            item.setStocktakeWeight(rs.getBigDecimal("stocktake_weight"));
            item.setStandardWeight(rs.getBigDecimal("standard_weight"));
            return item;
        });
    }

    /** 称重盘点写入参考数量、总重量和数据库当前时间，不更新实物/占用库存或库存流水。 */
    public int updateWeightStocktakeReference(Accessories inventory, BigDecimal virtualNumber){
        return jdbcTemplate.update("UPDATE fl_inventory_table SET virtual_number = ?, stocktake_weight = ?, stocktake_time = CURRENT_TIMESTAMP " +
                        "WHERE fl_inventory_id = ? AND storage_code = ? AND fl_code = ? AND complete = 1",
                virtualNumber, inventory.getTotalWeight(), inventory.getId(), inventory.getStorageCode(), inventory.getFlCode());
    }

    public boolean existsWeightStocktakeStorage(String storageCode){
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fl_storage_table WHERE storage_code = ?", Integer.class, storageCode);
        return count != null && count > 0;
    }

    public String codetoNameML(Accessories accessories){

        System.out.println(accessories.getMaterialType());

        String sql = "SELECT * FROM fabric_table WHERE fabric_code = ?";

        List<Fabric> fabrics =  jdbcTemplate.query(sql, new Object[]{accessories.getFlCode()}, ((rs, rowNum) -> {

            Fabric fabric = new Fabric();

            fabric.setFabricName(rs.getString("fabric_name"));

            fabric.setVatNo(rs.getString("vat_no"));

            fabric.setFabricColor(rs.getString("fabric_color"));

            return fabric;

        }));

        return fabrics.get(0).getFabricName()+" "+fabrics.get(0).getFabricColor()+" "+fabrics.get(0).getFabricSpec();

    }

    public List<Fabric> searchFabricInfo(Fabric fabric1){

        String sql = "SELECT * FROM fabric_table WHERE fabric_code = ?";

        return jdbcTemplate.query(sql, new Object[]{fabric1.getFabricCode()}, ((rs, rowNum) -> {

            Fabric fabric = new Fabric();

            fabric.setFabricCode(rs.getString("fabric_code"));

            fabric.setFabricName(rs.getString("fabric_name"));

            fabric.setVatNo(rs.getString("vat_no"));

            fabric.setFabricColor(rs.getString("fabric_color"));

            fabric.setFabricSpec(rs.getString("fabric_spec"));

            fabric.setFabricWidth(rs.getString("fabric_width"));

            fabric.setFabricWeight(rs.getString("fabric_weight"));

            fabric.setFabricUnit(rs.getString("fabric_unit"));

            return fabric;

        }));



    }



    @Transactional

    public String commitBox(List<Accessories> flList,String createTime){

        String flBoxCode = batchNoService.flBoxBatchNo();

        String sql = "INSERT INTO fl_box_table (fl_box_code,fl_code, fl_number, create_time,is_tuning,complete) VALUES (?, ?, ?, ?, ?, ?)";

        List<Object[]> batchArgs = new ArrayList<>();

        for (Accessories accessory : flList) {

            batchArgs.add(new Object[]{flBoxCode, accessory.getFlCode(), accessory.getFlNumber(), createTime,0,1});

        }

        int[] result = jdbcTemplate.batchUpdate(sql, batchArgs);

        if(result.length>0){

            return flBoxCode;

        }else{

            throw new RuntimeException("数据库操作失败");

        }

    }



    @Transactional

    public String commitBoxML(List<Accessories> flList,String createTime){
        String fabricBoxNo = batchNoService.fabricBoxBatchNo();
        String sql = "INSERT INTO fabric_box_table (fabric_box_code,fabric_code, create_time,is_tuning,complete,fabric_number) VALUES (?, ?, ?, ?, ?,?)";

        List<Object[]> batchArgs = new ArrayList<>();
        for (Accessories accessory : flList) {
            batchArgs.add(new Object[]{fabricBoxNo, accessory.getFlCode(),  createTime, 0 , 1 ,accessory.getFlNumber()});
        }
        int[] result = jdbcTemplate.batchUpdate(sql, batchArgs);

        if(result.length>0){
            return fabricBoxNo;
        }else{
            throw new RuntimeException("数据库操作失败");
        }

    }

    //查询箱明细

    public List<Object> searchBox(Accessories accessories){

        StringBuilder sql = new StringBuilder("SELECT * FROM fl_box_view WHERE 1=1");

        List<Object> params = new ArrayList<>();

        String flBoxCode = accessories.getFlBoxCode();

        if (flBoxCode != null && !flBoxCode.isEmpty()) {

            sql.append(" AND fl_box_code = ?");

            params.add(flBoxCode);

        }

        return jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setFlBoxCode(rs.getString("fl_box_code"));

            accessories1.setFlCode(rs.getString("fl_code"));

            accessories1.setFlName(rs.getString("fl_name"));

            accessories1.setFlNumber(rs.getInt("fl_number"));

            accessories1.setFlAllName(rs.getString("fl_all_name"));

            return accessories1;

            }

        ));

    }

    //分页查询箱库存

    public Map<String,Object> searchFlBoxData(Accessories accessories,Integer offset){

        StringBuilder sql = new StringBuilder("SELECT * FROM fl_box_view WHERE 1=1");

        StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM fl_box_view WHERE 1=1");

        List<Object> params = new ArrayList<>();

        List<Object> countParams = new ArrayList<>();



        if (accessories.getFlCode() != null && !accessories.getFlCode().isEmpty()) {

            sql.append(" AND fl_code = ?");

            countSql.append(" AND fl_code = ?");

            params.add(accessories.getFlCode());

            countParams.add(accessories.getFlCode());

        }

        if (accessories.getFlAllName() != null && !accessories.getFlAllName().isEmpty()) {
            sql.append(" AND fl_all_name LIKE CONCAT('%', ?, '%')");
            countSql.append(" AND fl_all_name LIKE CONCAT('%', ?, '%')");
            params.add(accessories.getFlAllName());
            countParams.add(accessories.getFlAllName());
        }

        sql.append(" LIMIT ?, ?");

        params.add(offset);

        params.add(accessories.getPageSize());



        List<Accessories> data =  jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setFlCode(rs.getString("fl_code"));

            accessories1.setFlName(rs.getString("fl_name"));

            accessories1.setFlColor(rs.getString("fl_color"));

            accessories1.setFlType(rs.getString("fl_type"));

            accessories1.setFlNumber(rs.getInt("fl_number"));

            accessories1.setFlBoxCode(rs.getString("fl_box_code")); //库位

            return accessories1;

        }

        ));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(),Integer.class );

        Map<String,Object> result = new HashMap<>();

        result.put("data",data);

        result.put("total",total);

        return result;

    }

    //分页查询面料库存

    public Map<String,Object> searchMlBoxData(Accessories accessories,Integer offset){

        StringBuilder sql = new StringBuilder("SELECT * FROM fabric_box_view WHERE 1=1");

        StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM fabric_box_view WHERE 1=1");

        List<Object> params = new ArrayList<>();

        List<Object> countParams = new ArrayList<>();



        if (accessories.getFlCode() != null && !accessories.getFlCode().isEmpty()) {

            sql.append(" AND fabric_code LIKE CONCAT('%', ?, '%')");

            countSql.append(" AND fabric_code LIKE CONCAT('%', ?, '%')");

            params.add(accessories.getFlCode());

            countParams.add(accessories.getFlCode());

        }

        if (accessories.getFlAllName() != null && !accessories.getFlAllName().isEmpty()) {

            sql.append(" AND fabric_name LIKE CONCAT('%', ?, '%')");

            countSql.append(" AND fabric_name LIKE CONCAT('%', ?, '%')");

            params.add(accessories.getFlAllName());

            countParams.add(accessories.getFlAllName());

        }

        sql.append(" LIMIT ?, ?");

        params.add(offset);

        params.add(accessories.getPageSize());



        List<Fabric> data =  jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Fabric fabric = new Fabric();

            fabric.setFabricCode(rs.getString("fabric_code"));

            fabric.setFabricName(rs.getString("fabric_name"));

            fabric.setFabricColor(rs.getString("fabric_color"));

            fabric.setFabricWidth(rs.getString("fabric_width"));

            fabric.setFabricWeight(rs.getString("fabric_weight"));

            fabric.setFabricBoxCode(rs.getString("fabric_box_code")); //库位

            return fabric;

        }

        ));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(),Integer.class );

        Map<String,Object> result = new HashMap<>();

        result.put("data",data);

        result.put("total",total);

        return result;

    }

    public List<Object> searchBoxML(Accessories accessories){

        StringBuilder sql = new StringBuilder("SELECT * FROM fabric_box_view WHERE 1=1");

        List<Object> params = new ArrayList<>();

        String flBoxCode = accessories.getFlBoxCode();

        if (flBoxCode != null && !flBoxCode.isEmpty()) {

            sql.append(" AND fabric_box_code = ?");

            params.add(flBoxCode);

        }

        return jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Fabric fabric = new Fabric();

            fabric.setFabricBoxCode(rs.getString("fabric_box_code"));

            fabric.setFabricCode(rs.getString("fabric_code"));

            fabric.setFabricName(rs.getString("fabric_name"));

            fabric.setFabricColor(rs.getString("fabric_color"));

            fabric.setFabricWidth(rs.getString("fabric_width"));

            return fabric;

        }

        ));

    }

    public Map<String,Object> selectFlDetailList(Integer offset, Accessories accessories){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_detail_table WHERE complete = 1");
        StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM fl_detail_table WHERE complete = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if (accessories.getHasStandardWeight() != null) {
            String condition = accessories.getHasStandardWeight()
                    ? " AND standard_weight IS NOT NULL" : " AND standard_weight IS NULL";
            sql.append(condition);
            countSql.append(condition);
        }

        // 列名固定，列表、计数及导出共用筛选。
        String[] filterColumns = {"fl_code", "fl_all_name", "fl_name", "fl_color", "fl_type"};
        String[] filterValues = {accessories.getFlCode(), accessories.getFlAllName(), accessories.getFlName(),
                accessories.getFlColor(), accessories.getFlType()};
        for (int i = 0; i < filterColumns.length; i++) {
            String value = filterValues[i];
            if (value != null && !value.trim().isEmpty()) {
                String condition = " AND " + filterColumns[i] + " LIKE CONCAT('%', ?, '%')";
                sql.append(condition);
                countSql.append(condition);
                params.add(value.trim());
                countParams.add(value.trim());
            }
        }

        sql.append(" LIMIT ?, ?");
        params.add(offset);
        params.add(accessories.getPageSize());

        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {
            Accessories accessory = new Accessories();
            accessory.setId(rs.getInt("fl_id"));
            accessory.setFlCode(rs.getString("fl_code"));
            accessory.setFlAllName(rs.getString("fl_all_name"));
            accessory.setFlName(rs.getString("fl_name"));
            accessory.setFlType(rs.getString("fl_type"));
            accessory.setFlColor(rs.getString("fl_color"));
            accessory.setSupplier(rs.getString("supplier"));
            accessory.setFlUnit(rs.getString("fl_unit"));
            accessory.setStandardWeight(rs.getBigDecimal("standard_weight"));
            accessory.setStandardUser(rs.getString("standard_user"));
            int standardNumber = rs.getInt("standard_number");
            accessory.setStandardNumber(rs.wasNull() ? null : standardNumber);
            return accessory;
            })
        );

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        Map<String, Object> result = new HashMap<>();
        result.put("data", data);
        result.put("total", total);
        return result;
    }
    public Map<String,Object> selectFlDetailListStockTask(Accessories accessories){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_detail_table WHERE complete = 1");
        StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM fl_detail_table WHERE complete = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if (accessories.getFlName() != null && !accessories.getFlName().isEmpty()) {
            sql.append(" AND fl_all_name = ? ");
            countSql.append(" AND fl_all_name = ? ");
            params.add(accessories.getFlName());
            countParams.add(accessories.getFlName());
        }

        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {
                    Accessories accessory = new Accessories();
                    accessory.setId(rs.getInt("fl_id"));
                    accessory.setFlCode(rs.getString("fl_code"));
                    accessory.setFlAllName(rs.getString("fl_all_name"));
                    accessory.setFlName(rs.getString("fl_name"));
                    accessory.setFlType(rs.getString("fl_type"));
                    accessory.setFlColor(rs.getString("fl_color"));
                    accessory.setSupplier(rs.getString("supplier"));
                    accessory.setFlUnit(rs.getString("fl_unit"));
                    return accessory;
                })
        );

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        Map<String, Object> result = new HashMap<>();
        result.put("data", data);
        result.put("total", total);
        return result;
    }

    /** 基础数据管理：分页查询面料档案。 */
    public Map<String, Object> selectFabricBaseList(Integer offset, Fabric fabric) {
        StringBuilder where = new StringBuilder(" FROM fabric_table f WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();
        if (fabric != null) {
            String[][] filters = {
                    {"f.fabric_code", fabric.getFabricCode()},
                    {"f.fabric_name", fabric.getFabricName()},
                    {"f.fabric_color", fabric.getFabricColor()},
                    {"f.fabric_spec", fabric.getFabricSpec()}
            };
            for (String[] filter : filters) {
                if (filter[1] != null && !filter[1].trim().isEmpty()) {
                    where.append(" AND ").append(filter[0]).append(" LIKE CONCAT('%', ?, '%')");
                    params.add(filter[1].trim());
                    countParams.add(filter[1].trim());
                }
            }
            if (fabric.getComplete() != null) {
                where.append(" AND f.complete = ?");
                params.add(fabric.getComplete());
                countParams.add(fabric.getComplete());
            }
            if (fabric.getHasFabricBox() != null) {
                where.append(fabric.getHasFabricBox()
                        ? " AND EXISTS (SELECT 1 FROM fabric_box_table fb WHERE fb.fabric_code = f.fabric_code AND fb.complete = 1)"
                        : " AND NOT EXISTS (SELECT 1 FROM fabric_box_table fb WHERE fb.fabric_code = f.fabric_code AND fb.complete = 1)");
            }
        }
        String dataSql = "SELECT f.fabric_id, f.fabric_code, f.fabric_name, f.fabric_spec, f.fabric_color, f.vat_no, " +
                "f.fabric_weight, f.fabric_width, f.fabric_unit, f.complete, " +
                "DATE_FORMAT(f.create_time, '%Y-%m-%d %H:%i:%s') create_time, " +
                "f.stocktake_number, DATE_FORMAT(f.stocktake_time, '%Y-%m-%d %H:%i:%s') stocktake_time, " +
                "DATE_FORMAT(f.instock_time, '%Y-%m-%d') instock_time, " +
                "(SELECT GROUP_CONCAT(DISTINCT fb.fabric_box_code ORDER BY fb.create_time SEPARATOR ', ') " +
                "FROM fabric_box_table fb WHERE fb.fabric_code = f.fabric_code AND fb.complete = 1) fabric_box_code" + where +
                " ORDER BY f.create_time DESC, f.fabric_id DESC LIMIT ?, ?";
        params.add(offset);
        params.add(fabric == null ? 200 : fabric.getPageSize());
        List<Fabric> data = jdbcTemplate.query(dataSql, params.toArray(), (rs, rowNum) -> {
            Fabric item = new Fabric();
            item.setFabricId(rs.getString("fabric_id"));
            item.setFabricCode(rs.getString("fabric_code"));
            item.setFabricName(rs.getString("fabric_name"));
            item.setFabricSpec(rs.getString("fabric_spec"));
            item.setFabricColor(rs.getString("fabric_color"));
            item.setVatNo(rs.getString("vat_no"));
            item.setFabricWeight(rs.getString("fabric_weight"));
            item.setFabricWidth(rs.getString("fabric_width"));
            item.setFabricUnit(rs.getString("fabric_unit"));
            item.setComplete(rs.getInt("complete"));
            item.setCreateTime(rs.getString("create_time"));
            item.setStocktakeNumber(rs.getString("stocktake_number"));
            item.setStocktakeTime(rs.getString("stocktake_time"));
            item.setInstockTime(rs.getString("instock_time"));
            item.setFabricBoxCode(rs.getString("fabric_box_code"));
            item.setHasFabricBox(item.getFabricBoxCode() != null && !item.getFabricBoxCode().trim().isEmpty());
            return item;
        });
        String countSql = "SELECT COUNT(*)" + where;
        Integer total = jdbcTemplate.queryForObject(countSql, countParams.toArray(), Integer.class);
        Map<String, Object> result = new HashMap<>();
        result.put("data", data);
        result.put("total", total == null ? 0 : total);
        return result;
    }



    public int addFlDetail(Accessories accessories){

        String sql = "INSERT INTO fl_detail_table " +
                "(fl_code, fl_all_name, fl_name, fl_type, fl_color, supplier, fl_unit,complete) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?,?)";

        String fl_all_name = accessories.getFlName() + accessories.getFlColor() + accessories.getFlType()  ;

        return jdbcTemplate.update(sql, accessories.getFlCode(), fl_all_name, accessories.getFlName(),
                accessories.getFlType(), accessories.getFlColor(), accessories.getSupplier(),
                accessories.getFlUnit(),1);

    }



    public int selectUser(String userName){
        String sql = "SELECT COUNT(*) FROM user_table WHERE user_name = ? and user_status = 1";
        return jdbcTemplate.queryForObject(sql, new Object[]{userName}, Integer.class);
    }

    public int Register(String userName, String password , String nickName,String createTime){
        String sql = "INSERT INTO user_table (user_name, user_pwd ,nick_name , user_status, create_time) VALUES (?, ? ,? ,? ,?)";
        return jdbcTemplate.update(sql, userName, password, nickName, 1,createTime);
    }

    public boolean existsRegistrationAccountForUpdate(String userName) {
        return !jdbcTemplate.queryForList("SELECT user_id FROM user_table WHERE user_name = ? FOR UPDATE",
                Integer.class, userName).isEmpty();
    }

    public List<User> selectPwd(String userName){
        String sql = "SELECT user_pwd,nick_name,user_id FROM user_table WHERE user_name = ?";
        return jdbcTemplate.query(sql, new Object[]{userName}, (rs,rowNum) -> {
            User user = new User();
            user.setUserPwd(rs.getString("user_pwd"));
            user.setNickName(rs.getString("nick_name"));
            user.setId(rs.getInt("user_id"));
            return user;
        });

    }

    public Map<String,Object> selectUserList(User user,Integer offset){
        StringBuilder where = new StringBuilder(" FROM user_table WHERE user_status = 1");
        List<Object> filters = new ArrayList<>();
        if (user.getNickName() != null && !user.getNickName().isEmpty()) {
            where.append(" AND nick_name LIKE CONCAT('%', ?, '%')");
            filters.add(user.getNickName());
        }
        String keyword = user.getSearchKeyword() == null ? "" : user.getSearchKeyword().trim();
        if (!keyword.isEmpty()) {
            where.append(" AND (nick_name LIKE CONCAT('%', ?, '%') OR user_name LIKE CONCAT('%', ?, '%'))");
            filters.add(keyword);
            filters.add(keyword);
        }

        List<Object> params = new ArrayList<>(filters);
        params.add(offset);
        params.add(user.getPageSize());
        Map<String,Object> response = new HashMap<>();
        List<User> userList = jdbcTemplate.query("SELECT *" + where + " LIMIT ?, ?", params.toArray(), ((rs, rowNum) -> {
            User user1 = new User();
            user1.setId(rs.getInt("user_id"));
            user1.setUserName(rs.getString("user_name"));
            user1.setNickName(rs.getString("nick_name"));
            user1.setUserStatus(rs.getInt("user_status"));
            user1.setCreateTime(rs.getString("create_time"));
            return user1;
        }));

        int total = jdbcTemplate.queryForObject("SELECT COUNT(*)" + where, filters.toArray(), Integer.class);
        response.put("data",userList);
        response.put("total",total);
        return response;
    }

    public Map<String,Object> checkBoxList(Accessories accessories,Integer offset){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_box_summary_view WHERE 1=1");
        StringBuilder count = new StringBuilder("SELECT COUNT(*) FROM fl_box_summary_view WHERE 1=1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(accessories.getFlBoxCode() != null && !accessories.getFlBoxCode().isEmpty()){
            sql.append(" AND fl_box_code LIKE CONCAT('%', ?, '%')");
            count.append(" AND fl_box_code LIKE CONCAT('%', ?, '%')");
            params.add(accessories.getFlBoxCode());
            countParams.add(accessories.getFlBoxCode());
        }

        if(accessories.getFlAllName() != null && !accessories.getFlAllName().isEmpty()){
            sql.append(" AND fl_all_name LIKE CONCAT('%', ?, '%')");
            count.append(" AND fl_all_name LIKE CONCAT('%', ?, '%')");
            params.add(accessories.getFlAllName());
            countParams.add(accessories.getFlAllName());
        }

        sql.append(" LIMIT ?, ?");
        params.add(offset);
        params.add(accessories.getPageSize());

        Map<String,Object> response = new HashMap<>();
        List<Accessories> accessoriesList = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setFlBoxCode(rs.getString("fl_box_code"));
            accessories1.setFlType(rs.getString("fl_type"));
            accessories1.setAllNum(rs.getInt("all_num"));
            accessories1.setCreateTime(rs.getString("create_time"));
            accessories1.setIsTuning(rs.getInt("is_tuning"));
            return accessories1;
        }));

        int total = jdbcTemplate.queryForObject(count.toString(), countParams.toArray(), Integer.class);
        response.put("data",accessoriesList);
        response.put("total",total);
        return response;
    }

    public List<Accessories> checkBoxDetail(Accessories accessories){

        String sql = "SELECT * FROM fl_box_view WHERE fl_box_code = ? and complete = 1";

        return jdbcTemplate.query(sql, new Object[]{accessories.getFlBoxCode()}, ((rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setFlCode(rs.getString("fl_code"));

            accessories1.setFlNumber(rs.getInt("fl_number"));

            accessories1.setFlAllName(rs.getString("fl_all_name"));

            return accessories1;

        }));

    }

    public List<Accessories> tuningWaveDetail( Accessories accessories){

        String sql = "SELECT * FROM tuning_wave_detail_view WHERE tuning_wave_code = ?";

        return jdbcTemplate.query(sql, new Object[]{accessories.getTuningWaveCode()}, ((rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setTuningWaveCode(rs.getString("tuning_wave_code"));

            accessories1.setFlBoxCode(rs.getString("fl_box_code"));

            accessories1.setFlCode(rs.getString("fl_code"));

            accessories1.setFlNumber(rs.getInt("fl_number"));

            accessories1.setFlAllName(rs.getString("fl_all_name"));

            return accessories1;

        }));

    }

    public Map<String,Object> tuningWaveList(TuningWave tuningWave,Integer offset){

        StringBuilder sql = new StringBuilder("SELECT * FROM tuning_wave_summary_view WHERE 1=1");

        StringBuilder count = new StringBuilder("SELECT COUNT(*) FROM tuning_wave_summary_view WHERE 1=1");

        List<Object> params = new ArrayList<>();

        List<Object> countParams = new ArrayList<>();



        if(tuningWave.getTuningWaveCode() != null && !tuningWave.getTuningWaveCode().isEmpty()){

            sql.append(" AND tuning_wave_code LIKE CONCAT('%', ?, '%')");

            count.append(" AND tuning_wave_code LIKE CONCAT('%', ?, '%')");

            params.add(tuningWave.getTuningWaveCode());

            countParams.add(tuningWave.getTuningWaveCode());

        }



        sql.append(" LIMIT ?, ?");

        params.add(offset);

        params.add(tuningWave.getPageSize());



        Map<String,Object> response = new HashMap<>();

        List<TuningWave> tuningWaveList = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            TuningWave tuningWave1 = new TuningWave();

            tuningWave1.setTuningWaveCode(rs.getString("tuning_wave_code"));

            tuningWave1.setBoxCount(rs.getString("box_count"));

            tuningWave1.setTicketNumber(rs.getString("ticket_number"));

            tuningWave1.setOperator(rs.getString("operator"));

            tuningWave1.setCreateTime(rs.getString("create_time"));

            return tuningWave1;

        }));

        int total = jdbcTemplate.queryForObject(count.toString(), countParams.toArray(), Integer.class);

        response.put("data",tuningWaveList);

        response.put("total",total);

        return response;

    }

    @Transactional

    public int tuningWave(TuningWave tuningWave){

        String sql = "insert into tuning_wave_table (tuning_wave_code,fl_box_code,ticket_number,operator,create_time) values (?,?,?,?,?)";

        String updateSql = "update fl_box_table set is_tuning = 1 where fl_box_code in (:flBoxCodes)";

        String code = batchNoService.TuningWaveBatchNo();

        List<Object[]> batchArgs = new ArrayList<>();

        List<String> flBoxCodes = tuningWave.getAccessories();

        for(String flBoxCode : flBoxCodes){

            batchArgs.add(new Object[]{code,flBoxCode,tuningWave.getTicketNumber(),tuningWave.getOperator(),tuningWave.getCreateTime()});

        }

        int[] result = jdbcTemplate.batchUpdate(sql, batchArgs);

        if(result.length>0){

            MapSqlParameterSource params = new MapSqlParameterSource();

            params.addValue("flBoxCodes", flBoxCodes);

            int updateCount = namedParameterJdbcTemplate.update(updateSql, params);

            return updateCount;

        }else{

            throw new RuntimeException("数据库操作失败");



        }

    }

    //库位查询

    public Map<String,Object> selectPositionList(Storage storage,Integer offset){
        StringBuilder where = new StringBuilder(" FROM fl_storage_table WHERE 1=1");
        List<Object> filters = new ArrayList<>();
        String storageCode = storage.getStorageCode() == null ? "" : storage.getStorageCode().trim();
        if (!storageCode.isEmpty()) {
            where.append(" AND storage_code LIKE CONCAT('%', ?, '%')");
            filters.add(storageCode);
        }

        List<Object> params = new ArrayList<>(filters);
        params.add(offset);
        params.add(storage.getPageSize());

        List<Storage> data = jdbcTemplate.query("SELECT *" + where + " LIMIT ?, ?", params.toArray(), ((rs, rowNum) -> {

            Storage storage1 = new Storage();

            storage1.setStorageCode(rs.getString("storage_code"));

            storage1.setStorageType(rs.getString("storage_type"));

            storage1.setBelongType(rs.getString("belong_type"));

            storage1.setPosition(rs.getString("position"));

            storage1.setCreateTime(rs.getString("create_time"));

            storage1.setCreateOperator(rs.getString("create_operator"));

            storage1.setComplete(rs.getInt("complete"));

            return storage1;

        }));

        int total = jdbcTemplate.queryForObject("SELECT COUNT(*)" + where, filters.toArray(), Integer.class);

        Map<String,Object> response = new HashMap<>();

        response.put("data",data);

        response.put("total",total);

        return response;

    }

    //删除箱明细

    public int deleteBoxDetail(Accessories accessories){

        String sql = "update fl_box_table set complete = 0 where fl_box_code = ? and fl_code = ? and complete = 1 limit 1";

        return jdbcTemplate.update(sql, accessories.getFlBoxCode(), accessories.getFlCode());

    }

    //辅料上架
    //获取库位id
    public List<Accessories> getStorageList(Accessories accessories){
        String sql = "select * from fl_storage_table where storage_code = ? and complete = 1";

        return jdbcTemplate.query(sql, new Object[]{accessories.getStorageCode()}, ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("fl_storage_id"));
            return accessories1;
        }));
    }

    public int selectAccessoriesStorageData(Accessories accessories){
        String sql = "select count(*) from fl_inventory_table where fl_code = ? and storage_code = ? and complete = 1";
        return jdbcTemplate.queryForObject(sql, new Object[]{accessories.getFlCode(),accessories.getStorageCode()},Integer.class);
    }

    public List<Accessories> selectAwaitCode(Accessories accessories){
        /*
         * 到货提醒以生产单为事实来源，不再依赖是否已经生成出库单。
         * OMS 仍待采购/待到货时，生产单的 OMS 可发数量可能为 0，但需求仍然
         * 应出现在待到货提醒中；已满足需求的生产单则不再重复提醒。
         */
        String sql = "SELECT src.source_no, "
                + "COALESCE(src.plan_order_date, src.schedule_time, src.create_time) AS plan_order_date, " +
                "sd.fl_name, sd.fl_color, sd.fl_type, " +
                "GREATEST(COALESCE(sd.demand, 0) - COALESCE((" +
                "SELECT SUM(od.stock_number) FROM fl_out_storage_detail_table od " +
                "JOIN fl_out_storage_table oo ON oo.fl_out_storage_id = od.fl_out_storage_id " +
                "WHERE oo.fl_source_no_id = src.fl_source_no_id " +
                "AND od.fl_code = sd.fl_code AND oo.complete > 0" +
                "), 0), 0) AS stock_number " +
                "FROM fl_source_detail_table sd " +
                "JOIN fl_source_no_table src ON src.fl_source_no_id = sd.fl_source_no_id " +
                "WHERE sd.fl_code = ? AND src.complete > 0 AND src.complete < 6 " +
                "AND COALESCE(sd.demand, 0) > COALESCE((" +
                "SELECT SUM(od.stock_number) FROM fl_out_storage_detail_table od " +
                "JOIN fl_out_storage_table oo ON oo.fl_out_storage_id = od.fl_out_storage_id " +
                "WHERE oo.fl_source_no_id = src.fl_source_no_id " +
                "AND od.fl_code = sd.fl_code AND oo.complete > 0" +
                "), 0) " +
                "ORDER BY COALESCE(src.plan_order_date, src.schedule_time, src.create_time) ASC, "
                        + "src.fl_source_no_id ASC";
        return jdbcTemplate.query(sql,new Object[]{accessories.getFlCode()}, ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setStorageCode(rs.getString("source_no"));
            accessories1.setCreateTime(rs.getString("plan_order_date"));
            accessories1.setFlName(rs.getString("fl_name"));
            accessories1.setFlColor(rs.getString("fl_color"));
            accessories1.setFlType(rs.getString("fl_type"));
            accessories1.setStockNumber(rs.getBigDecimal("stock_number"));
            return accessories1;
        }));
    }

    public int insertAccessoriesStorage(Accessories accessories,Integer storage_id){
        String sql = "insert into fl_inventory_table (fl_code,storage_code,storage_number,complete,fl_storage_id) values (?,?,?,?,?)";
        return jdbcTemplate.update(sql, accessories.getFlCode(), accessories.getStorageCode(), accessories.getStorageNumber(), 1,storage_id);
    }

    public int updateAccessoriesStorage(Accessories accessories){

        String sql = "update fl_inventory_table set storage_number = storage_number + ? where fl_code = ? and storage_code = ? and complete = 1 limit 1";

        return jdbcTemplate.update(sql, accessories.getStorageNumber(), accessories.getFlCode(), accessories.getStorageCode());

    }
    //正常上下架+按库位盘点
    public int insertAccessoriesFlow(Accessories accessories,Integer storage_id){
        String transactionType = "";
        String sql = "insert into fl_inventory_flow_table (fl_code,storage_code,storage_number,create_operator,create_time,complete,fl_in_storage_id,fl_storage_id,transaction_type) values (?,?,?,?,?,?,?,?,?)";
        if(accessories.getTransactionType() == null || accessories.getTransactionType().isEmpty()){
            transactionType = "PHYSICAL";
        }else{
            transactionType = accessories.getTransactionType();
        }
        return jdbcTemplate.update(sql, accessories.getFlCode(), accessories.getStorageCode(), accessories.getStorageNumber(), accessories.getCreateOperator(), accessories.getCreateTime(),1,accessories.getId(),storage_id,transactionType);
    }
    //按辅料盘点
    public int insertAccessoriesFlowStockTake(Accessories accessories){
        String sql = "insert into fl_inventory_flow_table (fl_code,storage_code,storage_number,create_operator,create_time,complete,transaction_type) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, accessories.getFlCode(), accessories.getStorageCode(), accessories.getRealNumber().subtract(accessories.getStorageNumber()), accessories.getCreateOperator(), accessories.getCreateTime(),1,"STOCKTAKE");
    }

    public int selectInStorageCode(Accessories accessories){

        String sql = "select count(*) from fl_in_storage_table where in_storage_code = ? and complete = 1";

        return jdbcTemplate.queryForObject(sql, new Object[]{accessories.getInStorageCode()},Integer.class);

    }

    public int insertInStorageCode(Accessories accessories){

        String sql = "insert into fl_in_storage_table " +
                "(in_storage_code,batch,create_operator,create_time,complete) values (?,?,?,?,?)";

        return jdbcTemplate.update(sql, accessories.getInStorageCode(), accessories.getBatch(),
                accessories.getCreateOperator(), accessories.getCreateTime(),1);

    }

    //辅料下架
    public int accessoriesDelist(Accessories accessories){
        // 只有当库存足够时才更新（storage_number - ? >= 0）
        String updateSql = "update fl_inventory_table set storage_number = storage_number - ? " +
                "where fl_code = ? and storage_code = ? and complete = 1 " +
                "and storage_number >= ? limit 1";
        return jdbcTemplate.update(updateSql,
                accessories.getStorageNumber(),           // 减去的数量
                accessories.getFlCode(),
                accessories.getStorageCode(),
                accessories.getStorageNumber());          // 库存必须 >= 这个值
    }

    /** 批量移库前锁定指定辅料在指定库位的有效库存；多条记录视为脏数据，由服务层拒绝。 */
    public List<Accessories> lockTransferInventory(String flCode, String storageCode) {
        String sql = "select fl_inventory_id, storage_number, occupy_number " +
                "from fl_inventory_table " +
                "where fl_code = ? and storage_code = ? and complete = 1 " +
                "order by fl_inventory_id for update";
        return jdbcTemplate.query(sql, new Object[]{flCode, storageCode}, (rs, rowNum) -> {
            Accessories item = new Accessories();
            item.setFlCode(flCode);
            item.setStorageCode(storageCode);
            item.setId(rs.getInt("fl_inventory_id"));
            item.setStorageNumber(rs.getBigDecimal("storage_number"));
            item.setOccupyNumber(rs.getBigDecimal("occupy_number"));
            return item;
        });
    }

    /** 按已锁定的库存行扣减原库位，避免并发下更新到另一条记录。 */
    public int transferSourceInventory(Integer inventoryId, BigDecimal transferNumber, BigDecimal occupiedNumber) {
        return jdbcTemplate.update(
                "update fl_inventory_table set storage_number = storage_number - ?, " +
                        "occupy_number = greatest(coalesce(occupy_number, 0) - ?, 0), version = version + 1 " +
                        "where fl_inventory_id = ? and complete = 1 and storage_number >= ?",
                transferNumber, occupiedNumber, inventoryId, transferNumber);
    }

    /** 按已锁定的目标库存行累加数量；若目标位置原无记录，则由服务层新增。 */
    public int transferTargetInventory(Integer inventoryId, BigDecimal transferNumber, BigDecimal occupiedNumber) {
        return jdbcTemplate.update(
                "update fl_inventory_table set storage_number = storage_number + ?, " +
                        "occupy_number = coalesce(occupy_number, 0) + ?, version = version + 1 " +
                        "where fl_inventory_id = ? and complete = 1",
                transferNumber, occupiedNumber, inventoryId);
    }

    /** 目标库位原来没有该辅料时，新增库存并同步携带已占用数量。 */
    public int insertAccessoriesTransferStorage(Accessories target, Integer storageId) {
        return jdbcTemplate.update(
                "insert into fl_inventory_table " +
                        "(fl_code,storage_code,storage_number,occupy_number,complete,fl_storage_id) " +
                        "values (?,?,?,?,1,?)",
                target.getFlCode(), target.getStorageCode(), target.getStorageNumber(),
                target.getOccupyNumber(), storageId);
    }

    /** 批量移库流水：source=true 写原库位负数流水，source=false 写目标库位正数流水。 */
    public int insertAccessoriesTransferFlow(Accessories flow, boolean source) {
        String transactionType = source ? "TRANSFER_OUT" : "TRANSFER_IN";
        return jdbcTemplate.update(
                "insert into fl_inventory_flow_table " +
                        "(fl_code,storage_code,storage_number,create_operator,create_time,complete,transaction_type) " +
                        "values (?,?,?,?,?,1,?)",
                flow.getFlCode(), flow.getStorageCode(), flow.getStorageNumber(),
                flow.getCreateOperator(), flow.getCreateTime(), transactionType);
    }

    //面料上架查询是否存在
    public List<Fabric> selectFabricStorageData(Fabric fabric){

        String sql = "select * from fabric_box_table where fabric_code = ? " +
                "order by complete desc, create_time desc limit 1";
        return jdbcTemplate.query(sql, new Object[]{fabric.getFabricCode()}, ((rs, rowNum) -> {
            Fabric fabric1 = new Fabric();
            fabric1.setFabricBoxCode(rs.getString("fabric_box_code"));
            fabric1.setComplete(rs.getInt("complete"));
            return fabric1;
        }));
    }

    /** 查询启用中的面料及其当前跺脚架关系。 */
    public List<Fabric> selectFabricShelvingState(Fabric fabric){
        String sql = "select f.fabric_code, f.fabric_weight, f.fabric_unit, " +
                "b.fabric_box_code, b.complete " +
                "from fabric_table f " +
                "left join fabric_box_table b on b.fabric_code = f.fabric_code " +
                "where f.fabric_code = ? and f.complete = 1 " +
                "order by b.complete desc, b.create_time desc limit 1";
        return jdbcTemplate.query(sql, new Object[]{fabric.getFabricCode()}, ((rs, rowNum) -> {
            Fabric current = new Fabric();
            current.setFabricCode(rs.getString("fabric_code"));
            current.setFabricWeight(rs.getString("fabric_weight"));
            current.setFabricUnit(rs.getString("fabric_unit"));
            current.setFabricBoxCode(rs.getString("fabric_box_code"));
            int complete = rs.getInt("complete");
            current.setComplete(rs.wasNull() ? null : complete);
            return current;
        }));
    }

    /** 校验跺脚架/库位编码是否存在。业务规则只要求 storage_code 存在。 */
    public boolean existsFabricStorageCode(String storageCode){
        String sql = "select count(*) from fl_storage_table where storage_code = ?";
        Integer count = jdbcTemplate.queryForObject(sql, new Object[]{storageCode}, Integer.class);
        return count != null && count > 0;
    }

    /** 按面料名称查询同款面料当前在架的存放位置（跺脚架+库位），取最早一条在架记录。 */
    public List<Fabric> selectSameNameFabricStorage(String fabricName){
        String sql = "select b.fabric_code, b.fabric_box_code, i.storage_code " +
                "from fabric_table f " +
                "join fabric_box_table b on b.fabric_code = f.fabric_code and b.complete = 1 " +
                "left join fabric_inventory_table i on i.fabric_box_code = b.fabric_box_code and i.complete = 1 " +
                "where f.fabric_name = ? " +
                "order by b.create_time asc limit 1";
        return jdbcTemplate.query(sql, new Object[]{fabricName}, ((rs, rowNum) -> {
            Fabric fabric1 = new Fabric();
            fabric1.setFabricCode(rs.getString("fabric_code"));
            fabric1.setFabricBoxCode(rs.getString("fabric_box_code"));
            fabric1.setStorageCode(rs.getString("storage_code"));
            return fabric1;
        }));
    }

    /** 面料盘点核验：查询跺脚架（库位）下在架的面料明细，按上架时间正序（最早的排前面）。 */
    public List<Fabric> selectFabricBoxDetail(String fabricBoxCode){
        String sql = "select b.fabric_code, b.fabric_box_code, b.create_time, " +
                "f.fabric_name, f.fabric_color, f.fabric_spec, f.fabric_width, f.fabric_weight, f.fabric_unit " +
                "from fabric_box_table b " +
                "join fabric_table f on f.fabric_code = b.fabric_code " +
                "where b.fabric_box_code = ? and b.complete = 1 " +
                "order by b.create_time asc";
        return jdbcTemplate.query(sql, new Object[]{fabricBoxCode}, ((rs, rowNum) -> {
            Fabric fabric1 = new Fabric();
            fabric1.setFabricCode(rs.getString("fabric_code"));
            fabric1.setFabricBoxCode(rs.getString("fabric_box_code"));
            fabric1.setFabricName(rs.getString("fabric_name"));
            fabric1.setFabricColor(rs.getString("fabric_color"));
            fabric1.setFabricSpec(rs.getString("fabric_spec"));
            fabric1.setFabricWidth(rs.getString("fabric_width"));
            fabric1.setFabricWeight(rs.getString("fabric_weight"));
            fabric1.setFabricUnit(rs.getString("fabric_unit"));
            return fabric1;
        }));
    }

    /** 面料数值盘点：列表及提交时锁定当前仍在架的有效面料。 */
    public List<Fabric> selectFabricStocktakeRows(String boxCode, String fabricCode, boolean lock) {
        String sql = "select f.fabric_code, f.fabric_name, f.fabric_color, f.fabric_spec, " +
                "f.fabric_width, f.fabric_weight, f.fabric_unit, f.stocktake_number, " +
                "date_format(f.stocktake_time, '%Y-%m-%d %H:%i:%s') stocktake_time, " +
                "date_format(f.instock_time, '%Y-%m-%d') instock_time " +
                "from fabric_table f where f.complete = 1 and exists (select 1 from fabric_box_table b " +
                "where b.fabric_code = f.fabric_code and b.fabric_box_code = ? and b.complete = 1)";
        List<Object> args = new ArrayList<>();
        args.add(boxCode);
        if (fabricCode != null) { sql += " and f.fabric_code = ?"; args.add(fabricCode); }
        sql += " order by f.fabric_code";
        if (lock) sql += " for update";
        return jdbcTemplate.query(sql, args.toArray(), (rs, rowNum) -> {
            Fabric row = new Fabric();
            row.setFabricCode(rs.getString("fabric_code"));
            row.setFabricBoxCode(boxCode);
            row.setFabricName(rs.getString("fabric_name"));
            row.setFabricColor(rs.getString("fabric_color"));
            row.setFabricSpec(rs.getString("fabric_spec"));
            row.setFabricWidth(rs.getString("fabric_width"));
            row.setFabricWeight(rs.getString("fabric_weight"));
            row.setFabricUnit(rs.getString("fabric_unit"));
            row.setInstockTime(rs.getString("instock_time"));
            row.setStocktakeNumber(rs.getString("stocktake_number"));
            row.setStocktakeTime(rs.getString("stocktake_time"));
            return row;
        });
    }

    public int updateFabricStocktake(Fabric fabric) {
        return jdbcTemplate.update("update fabric_table f join fabric_box_table b on b.fabric_code = f.fabric_code " +
                        "set f.stocktake_number = ?, f.instock_time = ?, f.stocktake_time = ? " +
                        "where f.fabric_code = ? and f.complete = 1 and b.fabric_box_code = ? and b.complete = 1",
                fabric.getStocktakeNumber(), fabric.getInstockTime() == null ? null : java.sql.Date.valueOf(fabric.getInstockTime()),
                fabric.getStocktakeTime(),
                fabric.getFabricCode(), fabric.getFabricBoxCode());
    }

    /** 面料盘点核验：查询面料当前在架的跺脚架（库位），无在架记录返回空列表。 */
    public List<Fabric> selectFabricCurrentBox(String fabricCode){
        String sql = "select b.fabric_code, b.fabric_box_code, b.create_time, " +
                "f.fabric_name, f.fabric_color, f.fabric_spec, f.fabric_width, f.fabric_weight, f.fabric_unit " +
                "from fabric_box_table b " +
                "join fabric_table f on f.fabric_code = b.fabric_code " +
                "where b.fabric_code = ? and b.complete = 1 " +
                "order by b.create_time asc limit 1";
        return jdbcTemplate.query(sql, new Object[]{fabricCode}, ((rs, rowNum) -> {
            Fabric fabric1 = new Fabric();
            fabric1.setFabricCode(rs.getString("fabric_code"));
            fabric1.setFabricBoxCode(rs.getString("fabric_box_code"));
            fabric1.setFabricName(rs.getString("fabric_name"));
            fabric1.setFabricColor(rs.getString("fabric_color"));
            fabric1.setFabricSpec(rs.getString("fabric_spec"));
            fabric1.setFabricWidth(rs.getString("fabric_width"));
            fabric1.setFabricWeight(rs.getString("fabric_weight"));
            fabric1.setFabricUnit(rs.getString("fabric_unit"));
            return fabric1;
        }));
    }

    public boolean existsActiveFabricBoxCode(String fabricBoxCode){
        String sql = "select count(*) from fabric_box_table where fabric_box_code = ? and complete = 1";
        Integer count = jdbcTemplate.queryForObject(sql, new Object[]{fabricBoxCode}, Integer.class);
        return count != null && count > 0;
    }

    //面料上架插入

    public int insertFabricStorage(Fabric fabric){

        String sql = "insert into fabric_box_table (fabric_code,fabric_box_code,complete,create_time,create_operator) values (?,?,?,?,?)";

        return jdbcTemplate.update(sql, fabric.getFabricCode(), fabric.getFabricBoxCode(), 1,fabric.getCreateTime(), fabric.getCreateOperator());

    }

    public List<Fabric> selectBoxInStorage(Fabric fabric){

        String sql = "select * from fabric_inventory_table where fabric_box_code = ? and complete = 1 limit 1";

        return jdbcTemplate.query(sql, new Object[]{fabric.getFabricBoxCode()}, ((rs, rowNum) -> {

            Fabric fabric1 = new Fabric();

            fabric1.setStorageCode(rs.getString("storage_code"));

            return fabric1;

        }));

    }

    //跺脚架新增库位

    public int insertFabricBoxStorage(Fabric fabric){

        String sql = "insert into fabric_inventory_table (fabric_box_code,storage_code,complete,create_time,create_operator) values (?,?,?,?,?)";

        return jdbcTemplate.update(sql, fabric.getFabricBoxCode(), fabric.getStorageCode(), 1,fabric.getCreateTime(), fabric.getCreateOperator());

    }

    public int updateFabricBoxStorage(Fabric fabric){

        String sql = "update fabric_inventory_table set storage_code = ? where fabric_box_code = ? limit 1";

        return jdbcTemplate.update(sql, fabric.getStorageCode() , fabric.getFabricBoxCode());

    }

    //面料上架更新complete

    public int updateFabricStorage(Fabric fabric){

        String sql = "update fabric_box_table set fabric_box_code = ?,complete = 1 where fabric_code = ? limit 1";

        return jdbcTemplate.update(sql, fabric.getFabricBoxCode(), fabric.getFabricCode());

    }

    public List<String> lockActiveFabricRacks(String fabricCode) {
        return jdbcTemplate.queryForList("SELECT fabric_box_code FROM fabric_box_table " +
                "WHERE fabric_code = ? AND complete = 1 FOR UPDATE", String.class, fabricCode);
    }

    /** 仅解除选中的有效在架关联，不修改面料档案或历史记录。 */
    public int delistSelectedFabricRack(String fabricCode, String rackCode) {
        return jdbcTemplate.update("UPDATE fabric_box_table SET complete = 0 " +
                "WHERE fabric_code = ? AND fabric_box_code = ? AND complete = 1", fabricCode, rackCode);
    }

    public int transferSelectedFabricRack(String fabricCode, String oldRack, String newRack) {
        return jdbcTemplate.update("UPDATE fabric_box_table SET fabric_box_code = ? " +
                "WHERE fabric_code = ? AND fabric_box_code = ? AND complete = 1", newRack, fabricCode, oldRack);
    }





    //面料重量更新

    public int fabricUpdate(Fabric fabric){

        String sql = "update fabric_table set fabric_weight = ?, fabric_unit = ? where fabric_code = ? limit 1";

        return jdbcTemplate.update(sql, fabric.getFabricWeight(),fabric.getFabricUnit(), fabric.getFabricCode());

    }

    //更新面料重量流水流水

    public int insertFabricFlow(Fabric fabric){

        String sql = "insert into fabric_flow_table " +
                "(fabric_code,old_storage_code,new_storage_code,operator_weight,create_operator,create_time) " +
                "values (?,?,?,?,?,?)";

        return jdbcTemplate.update(sql, fabric.getFabricCode(), fabric.getOldStorageCode(),
                fabric.getNewStorageCode(), fabric.getFabricWeightDiff(), fabric.getCreateOperator(), fabric.getCreateTime());

    }

    public int insertFabricFlow(Fabric fabric, String type) {
        return jdbcTemplate.update("INSERT INTO fabric_flow_table " +
                "(fabric_code,old_storage_code,new_storage_code,operator_weight,create_operator,create_time,`type`) " +
                "VALUES (?,?,?,?,?,?,?)", fabric.getFabricCode(), fabric.getOldStorageCode(),
                fabric.getNewStorageCode(), fabric.getFabricWeightDiff(), fabric.getCreateOperator(),
                fabric.getCreateTime(), type);
    }

    //查询辅料库位库存
    public Map<String, Object> searchFlInventoryData(Accessories accessories, int offset , int pageSize){
        String hasStandardWeightSql = "EXISTS (SELECT 1 FROM fl_detail_table d " +
                "WHERE d.fl_code = v.fl_code AND d.complete = 1 AND d.standard_weight IS NOT NULL)";
        String fromSql = " from fl_inventory_view v " +
                "left join fl_inventory_table i on i.fl_code = v.fl_code and i.storage_code = v.storage_code " +
                "and i.complete = 1 where v.complete = 1 " +
                "and exists (select 1 from fl_detail_table d_active where d_active.fl_code = v.fl_code " +
                "and d_active.complete = 1)";
        StringBuilder sql = new StringBuilder("select v.*, i.remark as inventory_remark, " +
                "i.virtual_number as inventory_virtual_number, " +
                "i.stocktake_weight as inventory_stocktake_weight, " +
                "date_format(i.stocktake_time, '%Y-%m-%d %H:%i:%s') as inventory_stocktake_time, " + hasStandardWeightSql +
                " as inventory_has_standard_weight, " +
                "(SELECT d.standard_weight FROM fl_detail_table d WHERE d.fl_code = v.fl_code " +
                "AND d.complete = 1 LIMIT 1) as inventory_standard_weight" + fromSql);
        StringBuilder countSql = new StringBuilder("select count(*)" + fromSql);
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if (accessories.getHasStocktake() != null) {
            String condition = accessories.getHasStocktake()
                    ? " AND i.virtual_number IS NOT NULL" : " AND i.virtual_number IS NULL";
            sql.append(condition);
            countSql.append(condition);
        }

        String start = accessories.getStocktakeStartDate();
        String end = accessories.getStocktakeEndDate();
        if ((start != null && !start.trim().isEmpty()) || (end != null && !end.trim().isEmpty())) {
            java.time.LocalDate from;
            java.time.LocalDate through;
            try {
                from = java.time.LocalDate.parse(start);
                through = java.time.LocalDate.parse(end);
                if (from.isAfter(through) || from.getYear() < 1000 || through.getYear() > 9998) {
                    throw new IllegalArgumentException();
                }
            } catch (Exception e) {
                throw new IllegalArgumentException("请选择有效的盘点开始和结束日期，开始日期不能晚于结束日期");
            }
            String condition = " AND i.stocktake_time >= ? AND i.stocktake_time < ?";
            sql.append(condition); countSql.append(condition);
            java.sql.Timestamp lower = java.sql.Timestamp.valueOf(from.atStartOfDay());
            java.sql.Timestamp upper = java.sql.Timestamp.valueOf(through.plusDays(1).atStartOfDay());
            params.add(lower); params.add(upper);
            countParams.add(lower); countParams.add(upper);
        }

        if (accessories.getHasStandardWeight() != null) {
            String condition = " AND " + (accessories.getHasStandardWeight() ? "" : "NOT ") + hasStandardWeightSql;
            sql.append(condition);
            countSql.append(condition);
        }

        if (accessories.getFlCode() != null && !accessories.getFlCode().isEmpty()) {
            sql.append(" and v.fl_code = ?");
            countSql.append(" and v.fl_code = ?");
            params.add(accessories.getFlCode());
            countParams.add(accessories.getFlCode());
        }

        if (accessories.getStorageCode() != null && !accessories.getStorageCode().isEmpty()) {
            sql.append(" and v.storage_code = ?");
            countSql.append(" and v.storage_code = ?");
            params.add(accessories.getStorageCode());
            countParams.add(accessories.getStorageCode());
        }

        if (accessories.getFlAllName() != null && !accessories.getFlAllName().isEmpty()) {
            sql.append(" and v.fl_all_name like ?");
            countSql.append(" and v.fl_all_name like ?");
            params.add("%" + accessories.getFlAllName() + "%");
            countParams.add("%" + accessories.getFlAllName() + "%");
        }

        // 字段名固定，查询值绑定参数；列表与总数使用相同筛选。
        String[] columns = {"v.fl_name", "v.fl_color", "v.fl_type"};
        String[] values = {accessories.getFlName(), accessories.getFlColor(), accessories.getFlType()};
        for (int index = 0; index < columns.length; index++) {
            if (values[index] != null && !values[index].trim().isEmpty()) {
                String condition = " and " + columns[index] + " like ?";
                String value = "%" + values[index].trim() + "%";
                sql.append(condition);
                countSql.append(condition);
                params.add(value);
                countParams.add(value);
            }
        }
        if(accessories.getIsFrozen() != null){
            sql.append(" and v.is_frozen = ?");
            countSql.append(" and v.is_frozen = ?");
            params.add(accessories.getIsFrozen());
            countParams.add(accessories.getIsFrozen());
        }

        sql.append(" and v.storage_number > 0");
        countSql.append(" and v.storage_number > 0");

        sql.append(" order by v.fl_code, v.storage_code limit ?,?");
        params.add(offset);
        params.add(pageSize);

        List<Accessories> list = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setFlCode(rs.getString("fl_code"));
            accessories1.setFlName(rs.getString("fl_name"));
            accessories1.setFlAllName(rs.getString("fl_all_name"));
            accessories1.setFlType(rs.getString("fl_type"));
            accessories1.setFlColor(rs.getString("fl_color"));
            accessories1.setFlUnit(rs.getString("fl_unit"));
            accessories1.setStorageCode(rs.getString("storage_code"));
            accessories1.setStorageNumber(rs.getBigDecimal("storage_number"));
            accessories1.setOccupyNumber(rs.getBigDecimal("occupy_number"));
            accessories1.setRemark(rs.getString("inventory_remark"));
            accessories1.setVirtualNumber(rs.getBigDecimal("inventory_virtual_number"));
            accessories1.setStocktakeWeight(rs.getBigDecimal("inventory_stocktake_weight"));
            accessories1.setStocktakeTime(rs.getString("inventory_stocktake_time"));
            accessories1.setStandardWeight(rs.getBigDecimal("inventory_standard_weight"));
            accessories1.setHasStandardWeight(rs.getBoolean("inventory_has_standard_weight"));
            accessories1.setComplete(rs.getInt("complete"));
            return accessories1;
        }));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        if (Boolean.TRUE.equals(accessories.getIncludeAccessoryStocktakeHistory())) {
            loadAccessoryStocktakeHistory(list);
        }
        if (Boolean.TRUE.equals(accessories.getIncludeLocationStocktakeHistory())) {
            loadLocationStocktakeHistory(list);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("data", list);
        result.put("total", total);
        return result;
    }

    private void loadAccessoryStocktakeHistory(List<Accessories> inventory) {
        Map<String, List<Accessories>> inventoryByCode = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Accessories item : inventory) {
            item.setAccessoryStocktakeStatus("NO_RECORD");
            String code = item.getFlCode();
            if (code != null && !code.isEmpty()) {
                inventoryByCode.computeIfAbsent(code, key -> new ArrayList<>()).add(item);
            }
        }
        if (inventoryByCode.isEmpty()) {
            return;
        }

        String sql = "SELECT fl_code, COUNT(CASE WHEN complete = 2 THEN 1 END) AS completed_count, " +
                "DATE_FORMAT(MAX(CASE WHEN complete = 2 THEN end_time END), '%Y-%m-%d') AS last_completed_date " +
                "FROM fl_stocktaking_view WHERE disabled = 0 AND fl_code IN (:codes) GROUP BY fl_code";
        namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("codes", inventoryByCode.keySet()), rs -> {
            List<Accessories> items = inventoryByCode.get(rs.getString("fl_code"));
            if (items == null) {
                return;
            }
            String status = rs.getInt("completed_count") > 0 ? "COMPLETED" : "NOT_COMPLETED";
            String date = rs.getString("last_completed_date");
            for (Accessories item : items) {
                item.setAccessoryStocktakeStatus(status);
                item.setLastAccessoryStocktakeDate(date);
            }
        });
    }

    private void loadLocationStocktakeHistory(List<Accessories> inventory) {
        Map<List<String>, List<Accessories>> inventoryByPair = new LinkedHashMap<>();
        for (Accessories item : inventory) {
            item.setLocationStocktaken(false);
            String flCode = item.getFlCode();
            String storageCode = item.getStorageCode();
            if (flCode != null && !flCode.isEmpty() && storageCode != null && !storageCode.isEmpty()) {
                inventoryByPair.computeIfAbsent(stocktakePair(flCode, storageCode), key -> new ArrayList<>()).add(item);
            }
        }
        if (inventoryByPair.isEmpty()) {
            return;
        }

        List<Object[]> pairs = new ArrayList<>();
        for (List<Accessories> items : inventoryByPair.values()) {
            Accessories item = items.get(0);
            pairs.add(new Object[]{item.getFlCode(), item.getStorageCode()});
        }
        String sql = "SELECT fl_code, stocktaking_storage, " +
                "DATE_FORMAT(MAX(end_time), '%Y-%m-%d %H:%i:%s') AS last_completed_time " +
                "FROM fl_stocktaking_storage_view " +
                "WHERE is_complete = 2 AND (fl_code, stocktaking_storage) IN (:pairs) " +
                "GROUP BY fl_code, stocktaking_storage";
        namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("pairs", pairs), rs -> {
            List<Accessories> items = inventoryByPair.get(stocktakePair(
                    rs.getString("fl_code"), rs.getString("stocktaking_storage")));
            if (items == null) {
                return;
            }
            String time = rs.getString("last_completed_time");
            for (Accessories item : items) {
                item.setLocationStocktaken(true);
                item.setLastLocationStocktakeTime(time);
            }
        });
    }

    private List<String> stocktakePair(String flCode, String storageCode) {
        return Arrays.asList(flCode.toUpperCase(Locale.ROOT), storageCode.toUpperCase(Locale.ROOT));
    }

    public int updateStorageRemark(String flCode, String storageCode, String remark) {
        return jdbcTemplate.update("update fl_inventory_table set remark = ? where fl_code = ? and storage_code = ? and complete = 1",
                remark, flCode, storageCode);
    }

    //查询面料库位库存

    private void appendFabricDateRange(StringBuilder sql, StringBuilder countSql,
            List<Object> params, List<Object> countParams, String column, String start, String end) {
        if ((start == null || start.trim().isEmpty()) && (end == null || end.trim().isEmpty())) return;
        java.time.LocalDate from;
        java.time.LocalDate through;
        try {
            from = java.time.LocalDate.parse(start);
            through = java.time.LocalDate.parse(end);
            if (from.isAfter(through) || from.getYear() < 1000 || through.getYear() > 9998) {
                throw new IllegalArgumentException();
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("请选择有效的开始和结束日期，开始日期不能晚于结束日期");
        }
        // 列名仅由本类固定传入；右边界为次日零点，包含结束日期全天。
        String condition = " and exists (select 1 from fabric_table df where df.fabric_code = v.fabric_code " +
                "and df." + column + " >= ? and df." + column + " < ?)";
        sql.append(condition);
        countSql.append(condition);
        java.sql.Timestamp lower = java.sql.Timestamp.valueOf(from.atStartOfDay());
        java.sql.Timestamp upper = java.sql.Timestamp.valueOf(through.plusDays(1).atStartOfDay());
        params.add(lower); params.add(upper);
        countParams.add(lower); countParams.add(upper);
    }

    public Map<String, Object> searchMlInventoryData(Accessories accessories, int offset ,int pageSize){

        StringBuilder sql = new StringBuilder("select v.*, " +
                "(select date_format(f.instock_time, '%Y-%m-%d') from fabric_table f " +
                "where f.fabric_code = v.fabric_code limit 1) as inventory_instock_time, " +
                "(select f.stocktake_number from fabric_table f where f.fabric_code = v.fabric_code limit 1) as inventory_stocktake_number, " +
                "(select date_format(f.stocktake_time, '%Y-%m-%d %H:%i:%s') from fabric_table f " +
                "where f.fabric_code = v.fabric_code limit 1) as inventory_stocktake_time " +
                "from fabric_inventory_view v where complete = 1");
        StringBuilder countSql = new StringBuilder("select count(*) from fabric_inventory_view v where complete = 1");

        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if (accessories.getFlCode() != null && !accessories.getFlCode().isEmpty()) {
            sql.append(" and fabric_code = ?");
            countSql.append(" and fabric_code = ?");
            params.add(accessories.getFlCode());
            countParams.add(accessories.getFlCode());
        }

        if (accessories.getStorageCode() != null && !accessories.getStorageCode().isEmpty()) {
            sql.append(" and storage_code = ?");
            countSql.append(" and storage_code = ?");
            params.add(accessories.getStorageCode());
            countParams.add(accessories.getStorageCode());
        }

        if (accessories.getFlColor() != null && !accessories.getFlColor().isEmpty()) {
            sql.append(" and fabric_color like ?");
            countSql.append(" and fabric_color like ?");
            params.add("%" + accessories.getFlColor() + "%");
            countParams.add("%" + accessories.getFlColor() + "%");
        }

        if (accessories.getFlAllName() != null && !accessories.getFlAllName().isEmpty()) {
            sql.append(" and fabric_name like ?");
            countSql.append(" and fabric_name like ?");
            params.add("%" + accessories.getFlAllName() + "%");
            countParams.add("%" + accessories.getFlAllName() + "%");
        }

        if(accessories.getFlBoxCode() != null && !accessories.getFlBoxCode().isEmpty()){
            sql.append(" and fabric_box_code = ?");
            countSql.append(" and fabric_box_code = ?");
            params.add(accessories.getFlBoxCode());
            countParams.add(accessories.getFlBoxCode());
        }

        appendFabricDateRange(sql, countSql, params, countParams, "stocktake_time",
                accessories.getStocktakeStartDate(), accessories.getStocktakeEndDate());
        appendFabricDateRange(sql, countSql, params, countParams, "instock_time",
                accessories.getProductionStartDate(), accessories.getProductionEndDate());

        if (accessories.getHasStocktake() != null) {
            String condition = " AND " + (accessories.getHasStocktake() ? "" : "NOT ") +
                    "EXISTS (SELECT 1 FROM fabric_table sf WHERE sf.fabric_code = v.fabric_code AND sf.stocktake_time IS NOT NULL)";
            sql.append(condition);
            countSql.append(condition);
        }
        if (accessories.getHasProductionDate() != null) {
            String condition = " AND " + (accessories.getHasProductionDate() ? "" : "NOT ") +
                    "EXISTS (SELECT 1 FROM fabric_table pf WHERE pf.fabric_code = v.fabric_code AND pf.instock_time IS NOT NULL)";
            sql.append(condition);
            countSql.append(condition);
        }

        sql.append(" limit ?,?");
        params.add(offset);
        params.add(pageSize);


        List<Fabric> list = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Fabric fabric = new Fabric();

            fabric.setStorageCode(rs.getString("storage_code"));

            fabric.setFabricBoxCode(rs.getString("fabric_box_code"));

            fabric.setFabricCode(rs.getString("fabric_code"));

            fabric.setFabricName(rs.getString("fabric_name"));

//            fabric.setVatNo(rs.getString("vat_no"));

            fabric.setFabricColor(rs.getString("fabric_color"));

//            fabric.setFabricSpec(rs.getString("fabric_spec"));

            fabric.setFabricWeight(rs.getString("fabric_weight"));

            fabric.setFabricWidth(rs.getString("fabric_width"));

            fabric.setCreateTime(rs.getString("create_time"));

            fabric.setCreateOperator(rs.getString("create_operator"));

            fabric.setFabricUnit(rs.getString("fabric_unit"));

            fabric.setInstockTime(rs.getString("inventory_instock_time"));
            fabric.setStocktakeNumber(rs.getString("inventory_stocktake_number"));
            fabric.setStocktakeTime(rs.getString("inventory_stocktake_time"));

            return fabric;

        }));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        Map<String, Object> result = new HashMap<>();

        result.put("data", list);

        result.put("total", total);

        return result;

    }









    /// ///////////////////////////////////////////////////////

    public List<Fabric> searchFabricName(String fbricName) {

        String sql = "SELECT * FROM fabric_table WHERE fabric_all_name LIKE CONCAT('%', ?, '%')";

        return jdbcTemplate.query(sql, new Object[]{fbricName}, ((rs, rowNum) -> {

            Fabric fabric = new Fabric();

            fabric.setFabricId(rs.getString("fabric_id"));

            fabric.setFabricAllName(rs.getString("fabric_all_name"));

            return fabric;

        }));

    }

    public String searchFabricCode(Fabric fabric){

        String sql = "insert into fabric_table (fabric_code, fabric_name, fabric_spec, fabric_color, vat_no, fabric_weight,fabric_width,create_time,complete,fabric_unit) values (?,?,?,?,?,?,?,?,?,?)";

        String code = batchNoService.FabricCodeBatchNo();

        int inserted = jdbcTemplate.update(sql, code, fabric.getFabricName(), fabric.getFabricSpec(), fabric.getFabricColor(), fabric.getVatNo(), fabric.getFabricWeight(), fabric.getFabricWidth(),fabric.getCreateTime(), 1,fabric.getFabricUnit());
        if (inserted != 1) throw new IllegalStateException("新增面料失败");

        return code;

    }



    public void insertPickingList(PickingListDTO pickingListDTO, String pickingNo){
        String sql = "insert into picking_table(picking_no,production_no,remark,create_operator,create_time,complete) values (?,?,?,?,?,?)";
        jdbcTemplate.update(sql,pickingNo , pickingListDTO.getProductionNo(),pickingListDTO.getRemark(), pickingListDTO.getCreateOperator(), pickingListDTO.getCreateTime(), 1);
    }

    public int[] insertPickingListDetail(List<Accessories> accessoriesList, String pickingNo){
        String sql = "insert into picking_detail_table(picking_no,fl_name,fl_color,fl_type,fl_number) values (?,?,?,?,?)";
        List<Object[]> batchArgs = new ArrayList<>();
        for (Accessories accessories : accessoriesList) {
            Object[] args = new Object[]{pickingNo, accessories.getFlName(), accessories.getFlColor(), accessories.getFlType(), accessories.getFlNumber()};
            batchArgs.add(args);
        }
        return jdbcTemplate.batchUpdate(sql, batchArgs);
    }

    public Map<String, Object> getPickingList(Accessories accessories, int offset, int pageSize) {
        StringBuilder sql = new StringBuilder("SELECT * FROM picking_table WHERE 1=1");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM picking_table WHERE 1=1");

        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();
        if (accessories.getPickingNo() != null && !accessories.getPickingNo().isEmpty()) {

            sql.append(" and picking_no = ?");

            countSql.append(" and picking_no = ?");

            params.add(accessories.getPickingNo());

            countParams.add(accessories.getPickingNo());

        }

        if (accessories.getCreateOperator() != null && !accessories.getCreateOperator().isEmpty()) {

            sql.append(" and create_operator = ?");

            countSql.append(" and create_operator = ?");

            params.add(accessories.getCreateOperator());

            countParams.add(accessories.getCreateOperator());

        }

        if(accessories.getComplete() != null){

            sql.append(" and complete = ?");

            countSql.append(" and complete = ?");

            params.add(accessories.getComplete());

            countParams.add(accessories.getComplete());

        }

        if(accessories.getPickingOperator() != null && !accessories.getPickingOperator().isEmpty()){

            sql.append(" and picking_operator = ?");

            countSql.append(" and picking_operator = ?");

            params.add(accessories.getPickingOperator());

            countParams.add(accessories.getPickingOperator());

        }

        sql.append(" order by create_time desc limit ?, ?");

        params.add(offset);

        params.add(pageSize);

        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setPickingNo(rs.getString("picking_no"));

            accessories1.setRemark(rs.getString("remark"));

            accessories1.setProductionNo(rs.getString("production_no"));

            accessories1.setCreateTime(rs.getString("create_time"));

            accessories1.setStartTime(rs.getString("start_time"));

            accessories1.setEndTime(rs.getString("end_time"));

            accessories1.setCreateOperator(rs.getString("create_operator"));

            accessories1.setPickingOperator(rs.getString("picking_operator"));

            accessories1.setComplete(rs.getInt("complete"));

            return accessories1;

        }));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        Map<String, Object> result = new HashMap<>();

        result.put("data", data);

        result.put("total", total);

        return result;

    }

    public Map<String, Object> getPickingListPda(Accessories accessories) {

        StringBuilder sql = new StringBuilder("SELECT * FROM picking_table WHERE 1=1");

        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM picking_table WHERE 1=1");

        List<Object> params = new ArrayList<>();

        List<Object> countParams = new ArrayList<>();

        if (accessories.getPickingNo() != null && !accessories.getPickingNo().isEmpty()) {

            sql.append(" and picking_no = ?");

            countSql.append(" and picking_no = ?");

            params.add(accessories.getPickingNo());

            countParams.add(accessories.getPickingNo());

        }

        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setPickingNo(rs.getString("picking_no"));

            accessories1.setStartTime(rs.getString("start_time"));

            accessories1.setEndTime(rs.getString("end_time"));

            accessories1.setPickingOperator(rs.getString("picking_operator"));

            accessories1.setComplete(rs.getInt("complete"));

            return accessories1;

        }));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        Map<String, Object> result = new HashMap<>();

        result.put("data", data);

        result.put("total", total);

        return result;

    }

    public List<Accessories> getPickingDetail(Accessories accessories){
        String sql = "SELECT * FROM picking_storage_view WHERE picking_no = ?";

        return jdbcTemplate.query(sql, new Object[]{accessories.getPickingNo()}, ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setFlName(rs.getString("fl_name"));
            accessories1.setFlColor(rs.getString("fl_color"));
            accessories1.setFlType(rs.getString("fl_type"));
            accessories1.setFlNumber(rs.getInt("fl_number"));
            accessories1.setStorageCode(rs.getString("storage_code"));
            return accessories1;
        }));

    }

    public void updatePickingListGet(Accessories accessories){

        String sql = "update picking_table set complete = ?,picking_operator=?,start_time=? where picking_no = ? and complete = 1";

        jdbcTemplate.update(sql,accessories.getComplete(),accessories.getPickingOperator(),accessories.getStartTime(),accessories.getPickingNo());

    }

    public void updatePickingListBack(Accessories accessories){

        String sql = "update picking_table set complete = ?,picking_operator=?,end_time=? where picking_no = ? and complete = 2";

        jdbcTemplate.update(sql,accessories.getComplete(),accessories.getPickingOperator(),accessories.getStartTime(),accessories.getPickingNo());

    }



    public int deleteFlBase(Accessories accessories){

        String sql = "update fl_detail_table set complete = 0 where fl_code = ?";

        return jdbcTemplate.update(sql,accessories.getFlCode());

    }

    public List<Integer> lockActiveAccessoryIds(List<Integer> ids){
        return namedParameterJdbcTemplate.queryForList(
                "SELECT fl_id FROM fl_detail_table WHERE fl_id IN (:ids) AND complete = 1 ORDER BY fl_id FOR UPDATE",
                new MapSqlParameterSource("ids", ids), Integer.class);
    }

    public int batchUpdateAccessoryStandardWeight(List<Integer> ids, BigDecimal weight, String operator){
        return namedParameterJdbcTemplate.update(
                "UPDATE fl_detail_table SET standard_weight = :weight, standard_user = :operator, standard_number = NULL " +
                        "WHERE fl_id IN (:ids) AND complete = 1",
                new MapSqlParameterSource("ids", ids).addValue("weight", weight).addValue("operator", operator));
    }

    public int updateFlBase(Accessories accessories){
        String sql = "update fl_detail_table set fl_name = ?,fl_color = ?,fl_type = ?,fl_all_name = ?," +
                "supplier = ?,fl_unit = ?";
        List<Object> params = new ArrayList<>(Arrays.asList(accessories.getFlName(), accessories.getFlColor(),
                accessories.getFlType(), accessories.getFlName()+accessories.getFlColor()+accessories.getFlType(),
                accessories.getSupplier(), accessories.getFlUnit()));
        // PC 直接维护单件克重时，旧清点件数不再适用，清空为 NULL。
        if (accessories.getStandardWeight() != null) {
            sql += ",standard_weight = ?,standard_user = ?,standard_number = NULL";
            params.add(accessories.getStandardWeight());
            params.add(accessories.getStandardUser());
        }
        sql += " where fl_code = ? and complete = 1";
        params.add(accessories.getFlCode());
        return jdbcTemplate.update(sql, params.toArray());
    }



    public Map<String,Object> getStorageOrderList(Accessories accessories,int offset,int pageSize){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_in_storage_table WHERE 1=1");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM fl_in_storage_table WHERE 1=1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();


        if(accessories.getInStorageCode() != null && !accessories.getInStorageCode().isEmpty()){
            sql.append(" and in_storage_code = ?");
            countSql.append(" and in_storage_code = ?");
            params.add(accessories.getInStorageCode());
            countParams.add(accessories.getInStorageCode());
        }

        if(accessories.getCreateOperator() != null && !accessories.getCreateOperator().isEmpty()){
            sql.append(" and create_operator = ?");
            countSql.append(" and create_operator = ?");
            params.add(accessories.getCreateOperator());
            countParams.add(accessories.getCreateOperator());
        }

        if(accessories.getComplete() != null){
            sql.append(" and complete = ?");
            countSql.append(" and complete = ?");
            params.add(accessories.getComplete());
            countParams.add(accessories.getComplete());
        }

        if(accessories.getStartTime() !=null && !accessories.getStartTime().isEmpty()){
            sql.append(" and create_time >= ? and create_time <= ?");
            countSql.append(" and create_time >= ? and create_time <= ?");
            params.add(accessories.getStartTime());
            params.add(accessories.getEndTime());
            countParams.add(accessories.getStartTime());
            countParams.add(accessories.getEndTime());
        }

        sql.append(" order by create_time desc limit ?,?");
        params.add(offset);
        params.add(pageSize);

        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("fl_in_storage_id"));
            accessories1.setInStorageCode(rs.getString("in_storage_code"));
            accessories1.setBatch(rs.getString("batch"));
            accessories1.setCreateOperator(rs.getString("create_operator"));
            accessories1.setCreateTime(rs.getString("create_time"));
            accessories1.setRemark(rs.getString("remark"));
            accessories1.setImageUrl(rs.getString("image_url"));
            accessories1.setComplete(rs.getInt("complete"));
            return accessories1;
        }));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        Map<String,Object> result = new HashMap<>();
        result.put("data",data);
        result.put("total",total);
        return result;
    }

    public int inStorageCodeComplete(Accessories accessories){
        String sql = "update fl_in_storage_table set complete = 2,remark = ?,image_url = ? where in_storage_code = ?";
        return jdbcTemplate.update(sql,accessories.getRemark(),accessories.getImageUrl(),accessories.getInStorageCode());
    }

    public List<Accessories> getStorageOrderDetail(Accessories accessories){

        String sql = "select \n" +
                "    b.fl_inventory_flow_id, \n" +
                "    b.is_in_lasenyun, \n" +
                "    a.fl_code, \n" +
                "    a.fl_all_name, \n" +
                "    b.storage_number, \n" +
                "    b.storage_code, \n" +
                "    b.create_time, \n" +
                "    h.batch\n" +
                "from fl_inventory_flow_table b\n" +
                "join fl_detail_table a on b.fl_code = a.fl_code\n" +
                "left join fl_in_storage_table h on h.fl_in_storage_id = b.fl_in_storage_id\n" +
                "where b.fl_in_storage_id = ? and b.complete > 0";

        return jdbcTemplate.query(sql, new Object[]{accessories.getId()}, (rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("fl_inventory_flow_id"));
            accessories1.setFlCode(rs.getString("fl_code"));
            accessories1.setFlAllName(rs.getString("fl_all_name"));
            accessories1.setStorageNumber(rs.getBigDecimal("storage_number"));
            accessories1.setStorageCode(rs.getString("storage_code"));
            accessories1.setCreateTime(rs.getString("create_time"));
            accessories1.setBatch(rs.getString("batch"));
            accessories1.setComplete(rs.getInt("is_in_lasenyun"));
            return accessories1;
        });

    }

    public int completeToZT(Accessories accessories,int complete) {
        String sql = "update fl_in_storage_table set complete = ? where in_storage_code = ?";
        return jdbcTemplate.update(sql,complete, accessories.getInStorageCode());
    }

    public void updatePartialComplete(List<Accessories> accessoriesList){
        String sql = "update fl_inventory_flow_table set is_in_lasenyun = 1 where fl_inventory_flow_id = ?";
        for (Accessories accessories : accessoriesList) {
            jdbcTemplate.update(sql,accessories.getId());
        }
    }

    public List<Accessories> getNoToZT(){

        String sql = "select in_storage_code,batch from fl_in_storage_table where complete = 2";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setInStorageCode(rs.getString("in_storage_code"));
            accessories1.setBatch(rs.getString("batch"));

            return accessories1;

        });

    }

    public int reportException(Accessories accessories){

        String sql = "insert into fl_in_anomaly_table (in_storage_code,create_time,create_operator,reason,complete) values (?,?,?,?,?)";

        return jdbcTemplate.update(sql,accessories.getInStorageCode(),accessories.getCreateTime(),accessories.getCreateOperator(),accessories.getReason(),1);

    }

    public Map<String,Object> selectExceptionList(Accessories accessories,int offset){

        StringBuilder sql = new StringBuilder("select * from fl_in_anomaly_table where 1=1");

        StringBuilder countSql = new StringBuilder("select count(*) from fl_in_anomaly_table where 1=1");

        List<Object> params = new ArrayList<>();

        List<Object> countParams = new ArrayList<>();

        if(accessories.getInStorageCode() != null) {

            sql.append(" and in_storage_code = ?");

            countSql.append(" and in_storage_code = ?");

            params.add(accessories.getInStorageCode());

            countParams.add(accessories.getInStorageCode());

        }

        sql.append(" limit ?,?");

        params.add(offset);

        params.add(accessories.getPageSize());

        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setId(rs.getInt("fl_in_anomaly_id"));

            accessories1.setInStorageCode(rs.getString("in_storage_code"));

            accessories1.setCreateOperator(rs.getString("create_operator"));

            accessories1.setCreateTime(rs.getString("create_time"));

            accessories1.setReason(rs.getString("reason"));

            accessories1.setRemark(rs.getString("remark"));

            accessories1.setComplete(rs.getInt("complete"));

            return accessories1;

        }));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        Map<String,Object> result = new HashMap<>();

        result.put("data",data);

        result.put("total",total);

        return result;



    }

    public int updateException(Accessories accessories){

        String sql = "update fl_in_anomaly_table set remark = ?,complete = 2 where fl_in_anomaly_id = ?";

        return jdbcTemplate.update(sql,accessories.getRemark(),accessories.getId());

    }



    public int deleteException(Accessories accessories){

        String sql = "update fl_in_anomaly_table set complete = 0 where fl_in_anomaly_id = ?";

        return jdbcTemplate.update(sql,accessories.getId());

    }

    public int insertSourceOrder(OriginOrder originOrder) {

        String sql = "insert into fl_source_no_table (source_no,target_style,count,factory,remark,create_time,create_operator,plan_order_date,schedule_time,complete,is_out_no,is_urgent) values (?,?,?,?,?,?,?,?,?,?,?,?)";



        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            ps.setString(1, originOrder.getSourceNo());

            ps.setString(2, originOrder.getTargetStyle());

            ps.setString(3, originOrder.getCount());

            ps.setString(4, originOrder.getFactory());

            ps.setString(5, originOrder.getRemark());

            ps.setString(6, originOrder.getCreateTime());

            ps.setString(7, originOrder.getCreateOperator());

            ps.setString(8, originOrder.getPlanOrderDate());

            ps.setString(9, originOrder.getScheduleTime());

            ps.setInt(10, 1);

            ps.setInt(11, 0);

            ps.setInt(12, 0);

            return ps;

        }, keyHolder);



        return keyHolder.getKey().intValue();

    }

    public int insertSourceOrderDetail(OriginOrder originOrder,Integer id){
        String sql = "insert into fl_source_detail_table (fl_source_no_id,fl_code,fl_name,fl_color,fl_type,demand,stock_number,direct_number,mine_number,occupy_number) values (?,?,?,?,?,?,?,?,?,?)";
        List<Accessories> list = originOrder.getAccessoriesList();
        for(Accessories accessories : list){
            // 服务层已经按供应商候选或显式编码解析；仓储层不再任意取第一条。
            jdbcTemplate.update(sql,id,accessories.getFlCode(),accessories.getFlName(),accessories.getFlColor(),
                    accessories.getFlType(),accessories.getDemand(),accessories.getStockNumber(),
                    accessories.getDirectNumber(),accessories.getMineNumber(),accessories.getOccupyNumber());
        }
        return 1;
    }
    //查询来源单列表
    public Map<String,Object> getSourceOrderList(OriginOrder originOrder,Integer offset){
        StringBuilder sql = new StringBuilder("select * from fl_source_no_table where complete > 0 ");
        StringBuilder countSql = new StringBuilder("select count(*) from fl_source_no_table where complete > 0 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(originOrder.getSourceNo() != null && !originOrder.getSourceNo().isEmpty()){
            sql.append(" and source_no = ?");
            countSql.append(" and source_no = ?");
            params.add(originOrder.getSourceNo());
            countParams.add(originOrder.getSourceNo());
        }

        if(originOrder.getCreateOperator() !=null && !originOrder.getCreateOperator().isEmpty()){
            sql.append(" and create_operator = ?");
            countSql.append(" and create_operator = ?");
            params.add(originOrder.getCreateOperator());
            countParams.add(originOrder.getCreateOperator());
        }

        if(originOrder.getTargetStyle() != null && !originOrder.getTargetStyle().isEmpty()){
            sql.append(" and target_style like concat ('%',?,'%') ");
            countSql.append(" and target_style like concat ('%',?,'%') ");
            params.add(originOrder.getTargetStyle());
            countParams.add(originOrder.getTargetStyle());
        }

        if (originOrder.getCount() != null && !originOrder.getCount().isEmpty()){
            sql.append(" and count like concat ('%',?,'%') ");
            countSql.append(" and count like concat ('%',?,'%')");
            params.add(originOrder.getCount());
            countParams.add(originOrder.getCount());
        }

        if(originOrder.getComplete() != null){
            sql.append(" and complete = ?");
            countSql.append(" and complete = ?");
            params.add(originOrder.getComplete());
            countParams.add(originOrder.getComplete());
        }

        if(originOrder.getStartTime() != null && !originOrder.getStartTime().isEmpty()){
            sql.append(" and create_time >= ? and create_time <= ?");
            countSql.append(" and create_time >= ? and create_time <= ?");
            params.add(originOrder.getStartTime());
            params.add(originOrder.getEndTime());
            countParams.add(originOrder.getStartTime());
            countParams.add(originOrder.getEndTime());
        }

        // 生产单列表按创建时间排序（与筛选口径一致）。
        sql.append(" order by create_time desc, fl_source_no_id desc limit ?,?");
        params.add(offset);
        params.add(originOrder.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        List<OriginOrder> list = jdbcTemplate.query(sql.toString(), params.toArray(),((rs, rowNum) -> {
            OriginOrder order = new OriginOrder();
            order.setMainId(rs.getInt("fl_source_no_id"));
            order.setSourceNo(rs.getString("source_no"));
            order.setTargetStyle(rs.getString("target_style"));
            order.setCount(rs.getString("count"));
            order.setFactory(rs.getString("factory"));
            order.setRemark(rs.getString("remark"));
            order.setUnexpectedSituation(rs.getString("unexpected_situation"));
            order.setIsUrgent(rs.getInt("is_urgent"));
            order.setCreateTime(rs.getString("create_time"));
            order.setCreateOperator(rs.getString("create_operator"));
            order.setPlanOrderDate(rs.getString("plan_order_date"));
            order.setScheduleTime(rs.getString("schedule_time"));
            order.setOmsOutStatus(rs.getInt("oms_out_status"));
            order.setOmsOutTime(rs.getString("oms_out_time"));
            order.setOmsOutOperator(rs.getString("oms_out_operator"));
            order.setPartialShippingTime(rs.getString("partial_shipping_time"));
            order.setCompleteShippingTime(rs.getString("complete_shipping_time"));
            order.setComplete(rs.getInt("complete"));
            order.setIsOutNo(rs.getInt("is_out_no"));
            return order;
        }));

        Map<String,Object> map = new HashMap<>();
        map.put("total",total);
        map.put("data",list);
        return map;
    }

    public int updateSourceOrderUrgent(Integer sourceNoId, Integer isUrgent){
        String sql = "UPDATE fl_source_no_table SET is_urgent = ? " +
                "WHERE fl_source_no_id = ? AND complete > 0";
        return jdbcTemplate.update(sql, isUrgent, sourceNoId);
    }

    public int updateSourceOrderSpecialSituation(Integer sourceNoId, String specialSituation){
        String sql = "UPDATE fl_source_no_table SET unexpected_situation = ? " +
                "WHERE fl_source_no_id = ? AND complete > 0";
        return jdbcTemplate.update(sql, specialSituation, sourceNoId);
    }

    /** 修改生产单的工厂与备注（只允许有效单）。 */
    public int updateSourceOrderFactoryRemark(Integer sourceNoId, String factory, String remark){
        String sql = "UPDATE fl_source_no_table SET factory = ?, remark = ? " +
                "WHERE fl_source_no_id = ? AND complete > 0";
        return jdbcTemplate.update(sql, factory, remark, sourceNoId);
    }

    /** 回填「合同签订时间」（时效开始时间）。 */
    public int updateSourceOrderPlanOrderDate(Integer sourceNoId, String planOrderDate){
        String sql = "UPDATE fl_source_no_table SET plan_order_date = ? WHERE fl_source_no_id = ? AND complete > 0";
        return jdbcTemplate.update(sql, planOrderDate, sourceNoId);
    }

    /** 更新「排单时间」（排单/排单变更消息）。 */
    public int updateSourceOrderScheduleTime(Integer sourceNoId, String scheduleTime){
        String sql = "UPDATE fl_source_no_table SET schedule_time = ? WHERE fl_source_no_id = ? AND complete > 0";
        return jdbcTemplate.update(sql, scheduleTime, sourceNoId);
    }

    /** 按生产单号查有效生产单 ID（用于合同签订消息自动匹配）。 */
    public Integer findActiveSourceOrderIdByNo(String sourceNo){
        if(sourceNo == null || sourceNo.trim().isEmpty()) return null;
        List<Integer> ids = jdbcTemplate.query("SELECT fl_source_no_id FROM fl_source_no_table "
                        + "WHERE source_no = ? AND complete > 0 ORDER BY fl_source_no_id DESC LIMIT 1",
                new Object[]{sourceNo.trim()}, (rs, rowNum) -> rs.getInt(1));
        return ids.isEmpty() ? null : ids.get(0);
    }

    public List<Accessories> getSourceOrderDetail(OriginOrder order){

        String sql = "select * from fl_source_detail_table where fl_source_no_id = ?";

        return jdbcTemplate.query(sql, new Object[]{order.getMainId()},((rs, rowNum) -> {
            Accessories accessories = new Accessories();
            accessories.setMainId(rs.getInt("fl_source_no_id"));
            accessories.setId(rs.getInt("fl_source_detail_id"));
            accessories.setFlCode(rs.getString("fl_code"));
            accessories.setFlName(rs.getString("fl_name"));
            accessories.setFlColor(rs.getString("fl_color"));
            accessories.setFlType(rs.getString("fl_type"));
            accessories.setDemand(rs.getBigDecimal("demand"));
            accessories.setStockNumber(rs.getBigDecimal("stock_number"));
            accessories.setDirectNumber(rs.getBigDecimal("direct_number"));
            accessories.setMineNumber(rs.getBigDecimal("mine_number"));
            accessories.setOccupyNumber(rs.getBigDecimal("occupy_number"));
            return accessories;

        }));

    }

    /** OMS库存核验时，已经生成过出库明细的辅料不再覆盖其仓库发数量。 */
    public boolean hasGeneratedOutboundForSourceDetail(Integer sourceNoId, String flCode){
        if(sourceNoId == null || flCode == null || flCode.trim().isEmpty()) return false;
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fl_out_storage_detail_table d " +
                        "JOIN fl_out_storage_table o ON o.fl_out_storage_id = d.fl_out_storage_id " +
                        "WHERE o.fl_source_no_id = ? AND d.fl_code = ? AND o.complete > 0 AND d.stock_number > 0",
                Integer.class, sourceNoId, flCode);
        return count != null && count > 0;
    }

    public int updateSourceDetailStockNumber(Integer detailId, BigDecimal stockNumber){
        return jdbcTemplate.update("UPDATE fl_source_detail_table SET stock_number = ? " +
                "WHERE fl_source_detail_id = ?", stockNumber, detailId);
    }

    /** 核验时同时刷新仓库发数（OMS asLoadQty）与 OMS 占用数（occupyQty）。 */
    public int updateSourceDetailOmsNumbers(Integer detailId, BigDecimal stockNumber, BigDecimal occupyNumber){
        return jdbcTemplate.update("UPDATE fl_source_detail_table SET stock_number = ?, occupy_number = ? " +
                "WHERE fl_source_detail_id = ?", stockNumber, occupyNumber, detailId);
    }

    /**
     * 统计带 OMS 数的明细条数：OMS 自动建单必然写 occupy_number（可为 0），
     * 手工导入（模版）不写该列，因此结果为 0 即可判定为手工建单。
     */
    public int countDetailsWithOmsNumbers(Integer sourceNoId){
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fl_source_detail_table WHERE fl_source_no_id = ? AND occupy_number IS NOT NULL",
                Integer.class, sourceNoId);
        return count == null ? 0 : count;
    }

    /** 取生产单备注，用于区分手工建单（模版导入）与 OMS 自动建单。 */
    public String findSourceOrderRemark(Integer sourceNoId){
        List<String> values = jdbcTemplate.query("SELECT remark FROM fl_source_no_table WHERE fl_source_no_id = ?",
                new Object[]{sourceNoId}, (rs, rowNum) -> rs.getString(1));
        return values.isEmpty() ? null : values.get(0);
    }

    public String findSourceNoById(Integer sourceNoId){
        List<String> values = jdbcTemplate.query("SELECT source_no FROM fl_source_no_table WHERE fl_source_no_id = ?",
                new Object[]{sourceNoId}, (rs, rowNum) -> rs.getString(1));
        return values.isEmpty() ? null : values.get(0);
    }

    public int insertOutOrder(OriginOrder originOrder, String code) {
        String sql = "insert into fl_out_storage_table (out_storage_code, fl_source_no_id, complete, create_time, create_operator) values (?,?,?,?,?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, code);
            ps.setInt(2, originOrder.getMainId());
            ps.setInt(3, 1);
            ps.setString(4, originOrder.getCreateTime());
            ps.setString(5, originOrder.getCreateOperator());
            return ps;
        }, keyHolder);

        return keyHolder.getKey().intValue();
    }

    //生成出库单详细

    public int insertOutOrderDetail(OriginOrder originOrder, Integer out_id) {
        return insertOutOrderDetail(out_id, getSourceOrderDetail(originOrder));
    }

    /** 按给定明细写出库单明细（数量已在服务层按出库规则算好，写入 stock_number 即本次出库数量）。 */
    public int insertOutOrderDetail(Integer out_id, List<Accessories> details) {
        String sql = "insert into fl_out_storage_detail_table (fl_out_storage_id, fl_code,stock_number,is_assign) values (?,?,?,?)";
        if (details == null) return 1;
        for (Accessories accessories : details) {
            if(accessories.getStockNumber() != null && accessories.getStockNumber().compareTo(BigDecimal.ZERO) > 0
                    && accessories.getFlCode() != null && !accessories.getFlCode().trim().isEmpty()){
                jdbcTemplate.update(sql, out_id, accessories.getFlCode(), accessories.getStockNumber(),0);
            }
        }
        return 1;
    }

    public Integer findActiveOutStorageId(Integer sourceNoId){
        List<Integer> ids = jdbcTemplate.query("SELECT fl_out_storage_id FROM fl_out_storage_table " +
                        "WHERE fl_source_no_id = ? AND complete > 0 ORDER BY fl_out_storage_id DESC LIMIT 1",
                new Object[]{sourceNoId}, (rs, rowNum) -> rs.getInt(1));
        return ids.isEmpty() ? null : ids.get(0);
    }

    public boolean addEligibleSourceDetailToOutbound(Integer sourceNoId, Integer outStorageId,
                                                       String flCode, BigDecimal quantity){
        if(quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0 || flCode == null || flCode.trim().isEmpty()) return false;
        Integer existing = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM fl_out_storage_detail_table d " +
                "JOIN fl_out_storage_table o ON o.fl_out_storage_id = d.fl_out_storage_id " +
                "WHERE o.fl_source_no_id = ? AND d.fl_code = ? AND d.stock_number > 0 AND o.complete > 0 AND o.complete < 6",
                Integer.class, sourceNoId, flCode);
        if(existing != null && existing > 0) return false;
        return jdbcTemplate.update("INSERT INTO fl_out_storage_detail_table " +
                "(fl_out_storage_id, fl_code, stock_number, is_assign) VALUES (?, ?, ?, 0)",
                outStorageId, flCode, quantity) > 0;
    }

    public int updateSourceOrderStatus(Integer id) {
        String sql = "update fl_source_no_table set is_out_no = 1 where fl_source_no_id = ?";
        return jdbcTemplate.update(sql, new Object[]{id});
    }

    /** 生成或补入出库明细前锁定生产单，避免并发请求重复创建出库单。 */
    public int lockSourceOrderOutboundStatus(Integer id) {
        String sql = "select is_out_no from fl_source_no_table where fl_source_no_id = ? for update";
        return jdbcTemplate.queryForObject(sql, new Object[]{id}, Integer.class);
    }

    //获取出库单列表
    public Map<String,Object> getOutStorageOrderList(OriginOrder originOrder,Integer offset){

        StringBuilder sql = new StringBuilder("select * from fl_out_storage_view where complete > 0 ");
        StringBuilder countSql = new StringBuilder("select count(*) from fl_out_storage_view where complete > 0 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(originOrder.getOutStorageCode() != null && !originOrder.getOutStorageCode().isEmpty()){
            sql.append(" and out_storage_code = ? ");
            countSql.append(" and out_storage_code = ? ");
            params.add(originOrder.getOutStorageCode());
            countParams.add(originOrder.getOutStorageCode());
        }

        if(originOrder.getSourceNo() != null && !originOrder.getSourceNo().isEmpty()){
            sql.append(" and source_no = ? ");
            countSql.append(" and source_no = ? ");
            params.add(originOrder.getSourceNo());
            countParams.add(originOrder.getSourceNo());
        }

        if(originOrder.getTargetStyle() != null && !originOrder.getTargetStyle().isEmpty()){
            sql.append(" and target_style like concat ('%',?,'%') ");
            countSql.append(" and target_style like concat ('%',?,'%') ");
            params.add(originOrder.getTargetStyle());
            countParams.add(originOrder.getTargetStyle());
        }

        if (originOrder.getCount() != null && !originOrder.getCount().isEmpty()){
            sql.append(" and count like concat ('%',?,'%') ");
            countSql.append(" and count like concat ('%',?,'%')");
            params.add(originOrder.getCount());
            countParams.add(originOrder.getCount());
        }

        if(originOrder.getCreateOperator() != null && !originOrder.getCreateOperator().isEmpty()){
            sql.append(" and create_operator = ? ");
            countSql.append(" and create_operator = ? ");
            params.add(originOrder.getCreateOperator());
            countParams.add(originOrder.getCreateOperator());
        }

        if(originOrder.getStartTime() != null && !originOrder.getStartTime().isEmpty()){
            // 列表的「创建时间」筛选按创建时间过滤（历史口径误用了时效开始时间 plan_order_date）。
            sql.append(" and create_time >= ? and create_time <= ?");
            countSql.append(" and create_time >= ? and create_time <= ?");
            params.add(originOrder.getStartTime());
            params.add(originOrder.getEndTime());
            countParams.add(originOrder.getStartTime());
            countParams.add(originOrder.getEndTime());
        }


        if(originOrder.getComplete() != null){
            sql.append(" and complete = ?");
            countSql.append(" and complete = ?");
            params.add(originOrder.getComplete());
            countParams.add(originOrder.getComplete());
        }

        if(originOrder.getFatherId() != null){
            sql.append(" and fl_source_no_id = ?");
            countSql.append(" and fl_source_no_id = ?");
            params.add(originOrder.getFatherId());
            countParams.add(originOrder.getFatherId());
        }

        // 出库单列表按创建时间排序（与筛选口径一致）。
        sql.append(" order by create_time desc, fl_source_no_id desc limit ?,? ");
        params.add(offset);
        params.add(originOrder.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        List<OriginOrder> originOrders = jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            OriginOrder originOrder1 = new OriginOrder();
            originOrder1.setId(rs.getInt("fl_out_storage_id"));
            originOrder1.setFatherId(rs.getInt("fl_source_no_id"));
            originOrder1.setSourceNo(rs.getString("source_no"));
            originOrder1.setOutStorageCode(rs.getString("out_storage_code"));
            originOrder1.setComplete(rs.getInt("complete"));
            originOrder1.setCreateTime(rs.getString("create_time"));
            originOrder1.setPlanOrderDate(rs.getString("plan_order_date"));
            originOrder1.setScheduleTime(rs.getString("schedule_time"));
            originOrder1.setOmsOutStatus(rs.getInt("oms_out_status"));
            originOrder1.setCreateOperator(rs.getString("create_operator"));
            originOrder1.setTargetStyle(rs.getString("target_style"));
            originOrder1.setCount(rs.getString("count"));
            return originOrder1;
        });
        Map<String,Object> result = new HashMap<>();
        result.put("total",total);
        result.put("data",originOrders);
        return result;
    }

    public List<Accessories> getOutStorageOrderDetail(OriginOrder originOrder){

        String sql = "select * from fl_out_storage_detail_view where fl_out_storage_id = ? and stock_number > 0";

        return jdbcTemplate.query(sql,new Object[]{originOrder.getId()},(rs,rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("fl_out_storage_detail_id"));
            accessories1.setFlCode(rs.getString("fl_code"));
            accessories1.setStockNumber(rs.getBigDecimal("stock_number"));
            accessories1.setFlName(rs.getString("fl_name"));
            accessories1.setFlColor(rs.getString("fl_color"));
            accessories1.setFlType(rs.getString("fl_type"));
            accessories1.setIsAssign(rs.getInt("is_assign"));
            accessories1.setFlUnit(rs.getString("fl_unit"));
            return accessories1;
        });
    }

    /** 加载实际待分配明细并加锁，防止重复生成拣货单。 */
    public List<Accessories> lockOutboundDetailsForPicking(Integer outId, Set<Integer> detailIds){
        String sql = "SELECT d.fl_out_storage_detail_id,d.fl_out_storage_id,o.fl_source_no_id," +
                "d.fl_code,d.stock_number,m.fl_name,m.fl_color,m.fl_type " +
                "FROM fl_out_storage_detail_table d JOIN fl_out_storage_table o ON o.fl_out_storage_id=d.fl_out_storage_id " +
                "LEFT JOIN fl_detail_table m ON m.fl_code=d.fl_code " +
                "WHERE d.fl_out_storage_id=:outId AND o.complete > 0 AND o.complete < 6 " +
                "AND d.fl_out_storage_detail_id IN (:detailIds) AND d.is_assign=0 AND d.stock_number>0 " +
                "ORDER BY d.fl_out_storage_detail_id FOR UPDATE";
        return namedParameterJdbcTemplate.query(sql,
                new MapSqlParameterSource("outId", outId).addValue("detailIds", detailIds), (rs, rowNum) -> {
                    Accessories item = new Accessories();
                    item.setId(rs.getInt("fl_out_storage_detail_id"));
                    item.setMainId(rs.getInt("fl_out_storage_id"));
                    item.setFatherId(rs.getInt("fl_source_no_id"));
                    item.setFlCode(rs.getString("fl_code"));
                    item.setStockNumber(rs.getBigDecimal("stock_number"));
                    item.setFlName(rs.getString("fl_name"));
                    item.setFlColor(rs.getString("fl_color"));
                    item.setFlType(rs.getString("fl_type"));
                    return item;
                });
    }

    //查询实际库存和可用库存（按库位维度返回，保留 storage_code）
    public List<Accessories> selectEnableStorageBatch(List<String> flCodes) {

        if (flCodes == null || flCodes.isEmpty()) {
            return new ArrayList<>();
        }

        // 动态生成占位符 ?,?,?
        String placeholders = flCodes.stream()
                .map(s -> "?")
                .collect(Collectors.joining(","));

        // complete=1：启用中；storage_number>0：有库存；is_frozen=0：未被冻结（报缺库位不参与分配）；storage_type!='暂存'：暂存区库位不参与分配
        String sql = "SELECT fl_code, storage_code, storage_number, occupy_number " +
                "FROM fl_inventory_view " +
                "WHERE fl_code IN (" + placeholders + ") " +
                "AND complete = 1 AND storage_number > 0 AND is_frozen = 0 AND storage_type != '暂存'";

        return jdbcTemplate.query(
                sql,
                flCodes.toArray(),  // 参数数组
                (rs, rowNum) -> {
                    Accessories accessories = new Accessories();
                    accessories.setFlCode(rs.getString("fl_code"));
                    accessories.setStorageCode(rs.getString("storage_code"));
                    accessories.setStorageNumber(rs.getBigDecimal("storage_number"));
                    accessories.setOccupyNumber(rs.getBigDecimal("occupy_number"));
                    return accessories;
                }
        );

    }

    //生成拣货单

    public Long addPackingOrder(String JhCode, List<Accessories> accessoriesList) {

        String sql = "INSERT INTO fl_picking_order_table " +
                "(picking_no, fl_source_no_id, fl_out_storage_id, create_time, create_operator, complete) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            ps.setString(1, JhCode);

            ps.setInt(2, accessoriesList.get(0).getFatherId());

            ps.setInt(3, accessoriesList.get(0).getMainId());

            ps.setString(4, accessoriesList.get(0).getCreateTime());

            ps.setString(5, accessoriesList.get(0).getCreateOperator());

            ps.setInt(6, 1);

            return ps;

        }, keyHolder);



        // 返回自增主键

        return keyHolder.getKey().longValue();

    }

    //用可用库存占用库存（按库位逐个占用，含乐观锁）

    //逻辑：将可用库存全部占用，按库位遍历，逐个 CAS 占用

    public List<Accessories> availableOccupyStorage(Accessories accessories){
        BigDecimal remaining = accessories.getAvailableNumber();  // 需要占用的可用库存总量

        // 1. 查出该 flCode 所有有可用库存的库位，按可用量降序
        // is_frozen=0：排除报缺冻结库位，不参与分配
        String querySql = "SELECT storage_code, " +
                "(storage_number - occupy_number) AS available " +
                "FROM fl_inventory_view " +
                "WHERE fl_code = ? " +
                "AND complete = 1 " +
                "AND is_frozen = 0 " +
                "AND storage_type != '暂存' " +
                "AND (storage_number - occupy_number) > 0 " +
                "ORDER BY available DESC";

        List<Map<String, Object>> locations = jdbcTemplate.queryForList(querySql, accessories.getFlCode());

        // 记录各库位实际占用量，用于生成拣货明细
        List<Accessories> occupiedLocations = new ArrayList<>();

        // 2. 逐个库位 CAS 占用
        for (Map<String, Object> loc : locations) {
            //如果剩余需要占用的数量 remaining 已经 ≤ 0，说明需求已经全部满足，跳出循环
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }

            BigDecimal available = (BigDecimal) loc.get("available");
            // 本次占用量：取剩余需求和库位可用量的较小值
            BigDecimal occupyQty = remaining.compareTo(available) < 0 ? remaining : available;

            // 乐观锁：CAS 更新，条件 (storage_number - occupy_number) >= occupyQty 确保不超占
            String updateSql = "UPDATE fl_inventory_table " +
                    "SET occupy_number = occupy_number + ?, " +
                    "    version = version + 1 " +
                    "WHERE fl_code = ? " +
                    "  AND storage_code = ? " +
                    "  AND (storage_number - occupy_number) >= ?";

            int rows = jdbcTemplate.update(updateSql,
                    occupyQty,
                    accessories.getFlCode(),
                    loc.get("storage_code").toString(),
                    occupyQty
            );

            if (rows > 0) {
                // 记录该库位实际占用量
                Accessories occupied = new Accessories();
                occupied.setFlCode(accessories.getFlCode());
                occupied.setStorageCode(loc.get("storage_code").toString());
                occupied.setStorageNumber(occupyQty);  // 借用 storageNumber 字段传递占用量
                occupiedLocations.add(occupied);

                // 只有 CAS 成功时才减少 remaining，保证 remaining 与实际占用量一致
                remaining = remaining.subtract(occupyQty);
            }
            // CAS 失败时不减少 remaining，继续尝试下一个库位
        }

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            throw new RuntimeException("可用库存合计不足，无法完成占用，剩余未占用：" + remaining);
        }

        return occupiedLocations;
    }

    //出库单明细新增 - 可用库存数（按各库位分别插入拣货明细）
    //occupiedLocations: 各库位实际占用量列表，由 availableOccupyStorage 返回
    public void addPackingOrderDetail_available(List<Accessories> occupiedLocations, Long id){

        String sql = "insert into fl_picking_order_detail_table (fl_picking_order_id,fl_code,storage_code,stock_number,complete) values (?,?,?,?,?)";

        for(Accessories loc : occupiedLocations){

            jdbcTemplate.update(sql,new Object[]{id, loc.getFlCode(), loc.getStorageCode(), loc.getStorageNumber(),0});

        }

    }

    //差值新增出库单明细（差值部分为未被拣货的剩余量，is_assign 固定为0）

    public void addOutStorageOrderDetail(Accessories accessories){

        String sql = "insert into fl_out_storage_detail_table (fl_out_storage_id,fl_code,stock_number,is_assign) values (?,?,?,?)";

        jdbcTemplate.update(sql,new Object[]{accessories.getMainId(),accessories.getFlCode(),accessories.getStockNumber().subtract(accessories.getAvailableNumber()),0});

    }

    //发货占用库存（按库位逐个占用，含乐观锁）

    //返回各库位实际占用量列表，用于生成对应库位的拣货明细

    public List<Accessories> stockOccupyStorage(Accessories accessories) {

        BigDecimal remaining = accessories.getStockNumber();  // 还需要占多少



        // 1. 查出该 flCode 所有库位，按可用库存降序

        // is_frozen=0：排除报缺冻结库位，不参与分配

        String querySql = "SELECT storage_code, " +

                "(storage_number - occupy_number) AS available " +

                "FROM fl_inventory_view " +

                "WHERE fl_code = ? " +

                "AND complete = 1 " +

                "AND is_frozen = 0 " +

                "AND storage_type != '暂存' " +

                "AND (storage_number - occupy_number) > 0 " +

                "ORDER BY available DESC";



        List<Map<String, Object>> locations = jdbcTemplate.queryForList(querySql, accessories.getFlCode());



        // 记录各库位实际占用量

        List<Accessories> occupiedLocations = new ArrayList<>();



        // 2. 逐个库位 CAS 占用

        for (Map<String, Object> loc : locations) {

            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {

                break;

            }



            BigDecimal available = (BigDecimal) loc.get("available");

            BigDecimal occupyQty = remaining.compareTo(available) < 0 ? remaining : available;



            // 乐观锁：CAS 更新，条件 (storage_number - occupy_number) >= occupyQty 确保不超占

            String updateSql = "UPDATE fl_inventory_table " +

                    "SET occupy_number = occupy_number + ?, " +

                    "    version = version + 1 " +

                    "WHERE fl_code = ? " +

                    "  AND storage_code = ? " +

                    "  AND (storage_number - occupy_number) >= ?";



            int rows = jdbcTemplate.update(updateSql,

                    occupyQty,

                    accessories.getFlCode(),

                    loc.get("storage_code").toString(),

                    occupyQty

            );



            if (rows > 0) {

                // 记录该库位实际占用量

                Accessories occupied = new Accessories();

                occupied.setFlCode(accessories.getFlCode());

                occupied.setStorageCode(loc.get("storage_code").toString());

                occupied.setStorageNumber(occupyQty);  // 借用 storageNumber 字段传递占用量

                occupiedLocations.add(occupied);



                // 只有 CAS 成功时才减少 remaining，保证 remaining 与实际占用量一致

                remaining = remaining.subtract(occupyQty);

            }

            // CAS 失败时不减少 remaining，继续尝试下一个库位

        }



        if (remaining.compareTo(BigDecimal.ZERO) > 0) {

            throw new RuntimeException("所有库位可用库存合计不足，剩余未占用：" + remaining);

        }



        return occupiedLocations;

    }

    //出库单明细 - 出库数（按各库位分别插入拣货明细）

    //occupiedLocations: 各库位实际占用量列表，由 stockOccupyStorage 返回

    public void addPackingOrderDetail_stock(List<Accessories> occupiedLocations, Long id){

        String sql = "insert into fl_picking_order_detail_table (fl_picking_order_id,fl_code,storage_code,stock_number,complete) values (?,?,?,?,?)";

        for(Accessories loc : occupiedLocations){

            jdbcTemplate.update(sql,new Object[]{id, loc.getFlCode(), loc.getStorageCode(), loc.getStorageNumber(),0});

        }

    }

    //短配时：将原出库单明细的 stock_number 修改为实际可用量

    //id: 原出库单明细 ID，availableNumber: 实际可用量（发货量缩减为此值）

    public void updateOutStorageDetailStockNumber(Integer id, BigDecimal availableNumber){

        String sql = "update fl_out_storage_detail_table set stock_number = ? where fl_out_storage_detail_id = ?";

        jdbcTemplate.update(sql, new Object[]{availableNumber, id});

    }

    //更新出库单详细状态（精确更新：仅更新被拣货的原出库单明细，不影响差值新增的明细）

    //accessoriesList 中的 id 为原出库单明细 ID，差值明细已被排除

    public int updateOutStorageOrderDetailStatus(List<Accessories> accessoriesList){

        String sql = "update fl_out_storage_detail_table set is_assign = 1 where fl_out_storage_detail_id = ?";

        int totalUpdated = 0;

        for(Accessories accessories : accessoriesList){

            int rows = jdbcTemplate.update(sql, new Object[]{accessories.getId()});

            totalUpdated += rows;

        }

        return totalUpdated;

    }



    // ========== 短拣相关方法 ==========



    /**

     * 查询指定拣货明细的需求数（fl_picking_order_detail_table.stock_number）

     * 备用方法：当前 submitShortage 已由前端直接传入 stockNumber（本库位拣货需求数），此方法暂不使用

     * @param detailId fl_picking_order_detail_id

     */

    public BigDecimal getPickingDetailStockNumber(Integer detailId){

        String sql = "select stock_number from fl_picking_order_detail_table where fl_picking_order_detail_id = ?";

        return jdbcTemplate.queryForObject(sql, new Object[]{detailId}, BigDecimal.class);

    }



    /**

     * 短拣时：将原拣货明细的 stock_number 更新为实际下架数，并标记 complete=1 已完成

     * @param detailId  fl_picking_order_detail_id

     * @param realNumber 实际下架数量

     * @param imageUrl  操作凭证图片

     */

    public void updatePickingDetailForShortage(Integer detailId, BigDecimal realNumber, String imageUrl){

        String sql = "update fl_picking_order_detail_table " +

                "set stock_number = ?, real_number = ?, image_url = ?, complete = 1 " +

                "where fl_picking_order_detail_id = ?";

        jdbcTemplate.update(sql, new Object[]{realNumber, realNumber, imageUrl, detailId});

    }



    /**

     * 短拣时：去其他库位查询该辅料是否存在可用库存（排除该拣货单中所有已分配的库位）

     * 返回有可用库存的库位列表，按可用量降序

     * 排除已分配库位是为了防止二次短拣时重新分配到已经拣过的库位（库位只能往下分配）

     * @param flCode                    辅料编码

     * @param pickingOrderId            拣货单 id，用于查该单中已有的 storage_code

     * @param currentStorageCode        当前发生短拣的库位（也需排除）

     */

    public List<Accessories> queryOtherStorageForShortage(String flCode, Integer pickingOrderId, String currentStorageCode){

        // 1. 先查出该拣货单中该辅料所有已有的 storage_code（已分配过的库位）

        String existSql = "SELECT DISTINCT storage_code FROM fl_picking_order_detail_table " +

                "WHERE fl_picking_order_id = ? AND fl_code = ? AND storage_code IS NOT NULL";

        List<String> existStorageCodes = jdbcTemplate.queryForList(existSql,

                new Object[]{pickingOrderId, flCode}, String.class);



        // 2. 构建排除条件：当前库位 + 已分配库位

        // 动态拼接 NOT IN 条件

        List<Object> params = new ArrayList<>();

        params.add(flCode);

        params.add(currentStorageCode);

        StringBuilder notInClause = new StringBuilder();

        if(!existStorageCodes.isEmpty()){

            notInClause.append(" AND storage_code NOT IN (");

            for(int i = 0; i < existStorageCodes.size(); i++){

                notInClause.append("?");

                if(i < existStorageCodes.size() - 1) notInClause.append(",");

                params.add(existStorageCodes.get(i));

            }

            notInClause.append(")");

        }



        // 3. 查询可用库存（排除当前库位、所有已分配库位、冻结库位）

        String sql = "SELECT storage_code, (storage_number - occupy_number) AS available " +

                "FROM fl_inventory_view " +

                "WHERE fl_code = ? " +

                "  AND storage_code != ? " +

                notInClause.toString() +

                "  AND complete = 1 " +

                "  AND is_frozen = 0 " +

                "  AND storage_type != '暂存' " +

                "  AND (storage_number - occupy_number) > 0 " +

                "ORDER BY available DESC";

        return jdbcTemplate.query(sql, params.toArray(), (rs, rowNum) -> {

            Accessories a = new Accessories();

            a.setStorageCode(rs.getString("storage_code"));

            a.setAvailableNumber(rs.getBigDecimal("available"));

            return a;

        });

    }



    /**

     * 短拣时：新增差值拣货明细记录

     * 若其他库位有库存则填入库位，否则 storage_code 为空（待补货）

     * @param pickingOrderId 拣货单 id

     * @param flCode         辅料编码

     * @param shortageQty    差值数量（原需求 - 实际下架）

     * @param targetStorageCode 目标库位（可为 null）

     */

    public void addPickingDetailForShortage(Integer pickingOrderId, String flCode, BigDecimal shortageQty, String targetStorageCode){

        String sql = "insert into fl_picking_order_detail_table " +
                "(fl_picking_order_id, fl_code, storage_code, stock_number, complete) " +
                "values (?, ?, ?, ?, 0)";

        jdbcTemplate.update(sql, new Object[]{pickingOrderId, flCode, targetStorageCode, shortageQty});
    }

    public void addOutDetailForShortage(Integer OutId, String flCode, BigDecimal shortageQty){

        String sql = "insert into fl_out_storage_detail_table " +
                "(fl_out_storage_id, fl_code, stock_number, is_assign) " +
                "values (?, ?, ?, 0)";

        jdbcTemplate.update(sql, new Object[]{OutId, flCode, shortageQty});
    }

    /**
     * Split the originally assigned outbound detail into the picked quantity
     * and a new pending shortage detail. The is_assign condition prevents a
     * previously inserted shortage detail from being reduced again.
     *
     * 使用当前拣货明细的原需求量定位对应的已分配出库明细。
     * totalDemandNumber 是同一辅料全部出库明细的汇总，可能包含既有未分配数量，
     * 不能用于匹配 is_assign=1 的当前明细。
     */
    public void updateOriginalOutStorageDetailForShortage(Integer outStorageId,
                                                            String flCode,
                                                            BigDecimal originalAssignedQty,
                                                            BigDecimal actualQty) {
        String sql = "UPDATE fl_out_storage_detail_table " +
                "SET stock_number = ? " +
                "WHERE fl_out_storage_id = ? " +
                "  AND fl_code = ? " +
                "  AND is_assign = 1 " +
                "  AND stock_number = ? " +
                "ORDER BY fl_out_storage_detail_id DESC " +
                "LIMIT 1";

        int updated = jdbcTemplate.update(sql, actualQty, outStorageId, flCode, originalAssignedQty);
        if (updated == 0) {
            throw new RuntimeException("短拣失败：未找到对应的已分配出库明细，flCode=" + flCode
                    + ", originalQty=" + originalAssignedQty);
        }
    }



    /**
     * 短拣时：库存下架——扣减实际库存和占用库存
     * storage_number -= realNumber（严格：必须库存充足）
     * occupy_number = GREATEST(0, occupy_number - occupyDeductQty)（宽容：不足时清零，不报错）
     * version + 1
     *
     * 乐观锁使用 storage_number 金额条件（而非 version 号），避免 getVersion 与 delist 非原子问题
     * occupy_number 使用 GREATEST 防止负值，避免前端 stockNumber 与 DB occupy_number 不匹配导致整条 WHERE 失效
     *
     */

    public void delistForShortage(String flCode, String storageCode, BigDecimal realNumber, BigDecimal occupyDeductQty){
        String sql = "UPDATE fl_inventory_table " +
                "SET storage_number = storage_number - ?, " +
                "    occupy_number = GREATEST(0, occupy_number - ?), " +
                "    version = version + 1 ,is_frozen = 1 " +
                "WHERE fl_code = ? " +
                "  AND storage_code = ? " +
                "  AND storage_number >= ?";

        int affected = jdbcTemplate.update(sql,
                realNumber, occupyDeductQty,
                flCode, storageCode,
                realNumber
        );

        if(affected == 0){
            throw new RuntimeException("短拣下架失败：实物库存不足(storage_number < " + realNumber + ")，flCode=" + flCode + ", storageCode=" + storageCode);
        }
    }


    /**
     * 短拣时：写实物库存流水（下架，记录负数）
     * 注意：占用库存变动不写流水，仅写实物库存流水
     */

    public void insertInventoryFlowForShortage(Integer storageId, String flCode, String storageCode,
                                               BigDecimal realNumber, String createTime, String createOperator){
        String sql = "INSERT INTO fl_inventory_flow_table " +
                "(fl_storage_id, storage_code, fl_code, storage_number, " +
                "create_time, create_operator, complete, transaction_type) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        jdbcTemplate.update(sql,
                storageId,
                storageCode,
                flCode,
                realNumber.negate(),  // 下架为负数
                createTime,
                createOperator,
                1,
                "PHYSICAL"
        );
    }


    /**
     * 在报缺表新增一条报缺记录（字段由调用方根据实际表结构填写，此处预留）
     */

    public void insertShortageRecord(Accessories accessories, BigDecimal shortageQty){

        String sql = "insert into fl_shortage_table (fl_code, storage_code, stock_number,real_number,complete,remark) values (?, ?, ?, ? ,? ,?)";

        jdbcTemplate.update(sql, new Object[]{accessories.getFlCode(), accessories.getStorageCode(),accessories.getStockNumber(), accessories.getRealNumber(), 0,accessories.getRemark()});

    }

    public List<Integer> findActiveSourceOrderIds(String sourceNo){
        String sql = "SELECT fl_source_no_id FROM fl_source_no_table " +
                "WHERE source_no = ? AND complete > 0 ORDER BY fl_source_no_id DESC";
        return jdbcTemplate.queryForList(sql, new Object[]{sourceNo}, Integer.class);
    }

    public int markSourceOrderShortage(Integer sourceNoId){
        String sql = "UPDATE fl_source_no_table SET unexpected_situation = '缺料' " +
                "WHERE fl_source_no_id = ? AND complete > 0";
        return jdbcTemplate.update(sql, sourceNoId);
    }

    public List<Integer> findShortageSourceOrderIds(String sourceNo){
        String sql = "SELECT fl_source_no_id FROM fl_source_no_table " +
                "WHERE source_no = ? AND (unexpected_situation = '缺料' " +
                "OR unexpected_situation LIKE '缺料（处理方案：%') " +
                "ORDER BY fl_source_no_id DESC";
        return jdbcTemplate.queryForList(sql, new Object[]{sourceNo}, Integer.class);
    }

    public int updateSourceShortageSolution(Integer sourceNoId, String unexpectedSituation){
        String sql = "UPDATE fl_source_no_table SET unexpected_situation = ? WHERE fl_source_no_id = ?";
        return jdbcTemplate.update(sql, unexpectedSituation, sourceNoId);
    }



    /**
     * 短拣时：对新库位占用差值数量的库存（含乐观锁 CAS）
     * occupy_number += shortageQty，version + 1
     * 条件：(storage_number - occupy_number) >= shortageQty 确保不超占
     */

    public boolean occupyStorageForShortage(String flCode, String storageCode, BigDecimal shortageQty){

        String sql = "UPDATE fl_inventory_table " +

                "SET occupy_number = occupy_number + ?, " +

                "    version = version + 1 " +

                "WHERE fl_code = ? " +

                "  AND storage_code = ? " +

                "  AND complete = 1 " +

                "  AND is_frozen = 0 " +

                "  AND (storage_number - occupy_number) >= ?";

        int affected = jdbcTemplate.update(sql, shortageQty, flCode, storageCode, shortageQty);

        return affected > 0;

    }



    /**
     * 报缺时冻结库位——将该库位的库存记录标记为 is_frozen=1
     * 被冻结的库位不再参与出库单验证库存、生成拣货单、报缺查询、分配剩余库位等任何分配流程
     * @param flCode      辅料编码
     * @param storageCode 需要冻结的库位编码
     */
    public void freezeStorageForShortage(String flCode, String storageCode){

        String sql = "UPDATE fl_inventory_table " +
                "SET is_frozen = 1, version = version + 1 " +
                "WHERE fl_code = ? AND storage_code = ?";
        jdbcTemplate.update(sql, flCode, storageCode);

    }



    // ========== 短拣相关方法 END =========

    //查询拣货单

    public Map<String,Object> getPickingOrderList(OriginOrder originOrder,int offset){
        StringBuilder sql = new StringBuilder("select * from fl_picking_order_view where complete > 0 ");
        StringBuilder countSql = new StringBuilder("select count(*) from fl_picking_order_view where complete > 0 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if (originOrder.getPickingOperator() != null && !originOrder.getPickingOperator().trim().isEmpty()) {
            sql.append(" and picking_operator like concat('%', ?, '%')");
            countSql.append(" and picking_operator like concat('%', ?, '%')");
            params.add(originOrder.getPickingOperator().trim());
            countParams.add(originOrder.getPickingOperator().trim());
        }

        if(originOrder.getSourceNo() != null && !originOrder.getSourceNo().isEmpty()){
            sql.append(" and source_no = ? ");
            countSql.append(" and source_no = ? ");
            params.add(originOrder.getSourceNo());
            countParams.add(originOrder.getSourceNo());
        }

        if(originOrder.getPickingNo() != null && !originOrder.getPickingNo().isEmpty()){
            sql.append(" and picking_no = ? ");
            countSql.append(" and picking_no = ? ");
            params.add(originOrder.getPickingNo());
            countParams.add(originOrder.getPickingNo());
        }

        if(originOrder.getOutStorageCode() != null && !originOrder.getOutStorageCode().isEmpty()){
            sql.append(" and out_storage_code = ? ");
            countSql.append(" and out_storage_code = ? ");
            params.add(originOrder.getOutStorageCode());
            countParams.add(originOrder.getOutStorageCode());
        }

        if(originOrder.getTargetStyle() != null && !originOrder.getTargetStyle().isEmpty()){
            sql.append(" and target_style like concat ('%',?,'%') ");
            countSql.append(" and target_style like concat ('%',?,'%') ");
            params.add(originOrder.getTargetStyle());
            countParams.add(originOrder.getTargetStyle());
        }

        if (originOrder.getCount() != null && !originOrder.getCount().isEmpty()){
            sql.append(" and count like concat ('%',?,'%') ");
            countSql.append(" and count like concat ('%',?,'%')");
            params.add(originOrder.getCount());
            countParams.add(originOrder.getCount());
        }

        if(originOrder.getComplete() != null){
            sql.append(" and complete = ?");
            countSql.append(" and complete = ?");
            params.add(originOrder.getComplete());
            countParams.add(originOrder.getComplete());
        }

        if(originOrder.getStartTime() != null && !originOrder.getStartTime().isEmpty()){
            sql.append(" and pick_time >= ? and pick_time <= ?");
            countSql.append(" and pick_time >= ? and pick_time <= ?");
            params.add(originOrder.getStartTime());
            params.add(originOrder.getEndTime());
            countParams.add(originOrder.getStartTime());
            countParams.add(originOrder.getEndTime());
        }

        if(originOrder.getEndTimeFirst() != null && !originOrder.getEndTimeFirst().isEmpty()){
            sql.append(" and end_time >= ? and end_time <= ?");
            countSql.append(" and end_time >= ? and end_time <= ?");
            params.add(originOrder.getEndTimeFirst());
            params.add(originOrder.getEndTimeLast());
            countParams.add(originOrder.getEndTimeFirst());
            countParams.add(originOrder.getEndTimeLast());
        }

        // 拣货单视图不包含生产单时效字段，按拣货单创建时间排序。
        sql.append(" order by create_time desc limit ?,?");
        params.add(offset);
        params.add(originOrder.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        List<OriginOrder> data = jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            OriginOrder order = new OriginOrder();
            order.setId(rs.getInt("fl_picking_order_id"));
            order.setMainId(rs.getInt("fl_out_storage_id"));
            order.setFatherId(rs.getInt("fl_source_no_id"));
            order.setSourceNo(rs.getString("source_no"));
            order.setPickingNo(rs.getString("picking_no"));
            order.setOutStorageCode(rs.getString("out_storage_code"));
            order.setCreateTime(rs.getString("create_time"));
            order.setCreateOperator(rs.getString("create_operator"));
            order.setComplete(rs.getInt("complete"));
            order.setPickingOperator(rs.getString("picking_operator"));
            order.setStartTime(rs.getString("start_time"));
            order.setEndTime(rs.getString("end_time"));
            order.setPickTime(rs.getString("pick_time"));
            order.setTargetStyle(rs.getString("target_style"));
            order.setCount(rs.getString("count"));
            order.setFactory(rs.getString("factory"));
            return order;
        });

        Map<String,Object> result = new HashMap<>();

        result.put("total",total);

        result.put("data",data);

        return result;

    }

    //查询拣货单详情
    public List<Accessories> getPickingOrderDetailList(OriginOrder originOrder){
        return getPickingDetails(Collections.singletonList(originOrder.getId()));
    }

    public List<Accessories> getPickingDetails(Collection<Integer> pickingIds){
        if(pickingIds.isEmpty()) return Collections.emptyList();
        String sql = "SELECT * FROM fl_picking_order_detail_view WHERE fl_picking_order_id IN (:pickingIds)";
        return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("pickingIds", pickingIds), (rs, rowNum) -> {
            Accessories accessories = new Accessories();
            accessories.setId(rs.getInt("fl_picking_order_detail_id"));
            accessories.setFlCode(rs.getString("fl_code"));
            accessories.setFlName(rs.getString("fl_name"));
            accessories.setFlColor(rs.getString("fl_color"));
            accessories.setFlType(rs.getString("fl_type"));
            accessories.setStorageCode(rs.getString("storage_code"));
            accessories.setStockNumber(rs.getBigDecimal("stock_number"));
            accessories.setRealNumber(rs.getBigDecimal("real_number"));
            accessories.setImageUrl(rs.getString("image_url"));
            accessories.setComplete(rs.getInt("complete"));
            accessories.setRemark(rs.getString("remark"));
            accessories.setFlType(rs.getString("fl_type"));
            accessories.setFlUnit(rs.getString("fl_unit"));
            accessories.setReason(rs.getString("target_style"));
            accessories.setFlAllName(rs.getString("count"));
            accessories.setFactory(rs.getString("factory"));
            return accessories;
        });

    }

    //分配拣货单

    public int assignPickingOrder(OriginOrder originOrder){

        String pickSql = "update fl_picking_order_table set user_id = ?,pick_time = ?,complete = 2 where fl_picking_order_id = ?";

        return jdbcTemplate.update(pickSql,new Object[]{originOrder.getUserId(),originOrder.getPickTime(),originOrder.getId()});

    }

    //pda拣货单查询

    public List<OriginOrder> getPickingOrderByUserId(OriginOrder originOrder){
        StringBuilder sql = new StringBuilder("select * from fl_picking_order_view where complete > 1 ");
        List<Object> params = new ArrayList<>();

        if(originOrder.getUserId() != null){
            sql.append(" and user_id = ?");
            params.add(originOrder.getUserId());
        }

        if(originOrder.getPickingNo() != null && !originOrder.getPickingNo().isEmpty()){
            sql.append(" and picking_no like ?");
            params.add("%" + originOrder.getPickingNo() + "%");
        }

        if (originOrder.getTargetStyle() != null && !originOrder.getTargetStyle().isEmpty()){
            sql.append( " and target_style like ?" );
            params.add( "%" + originOrder.getTargetStyle() + "%" );
        }
        if (originOrder.getCount() != null && !originOrder.getCount().isEmpty()){
            sql.append( " and count like ?" );
            params.add( "%" + originOrder.getCount() + "%" );
        }

        sql.append(" order by pick_time desc limit 20");



        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            OriginOrder order = new OriginOrder();
            order.setId(rs.getInt("fl_picking_order_id"));
            order.setPickingNo(rs.getString("picking_no"));
            order.setPickTime(rs.getString("pick_time"));
            order.setComplete(rs.getInt("complete"));
            order.setFactory(rs.getString("factory"));
            order.setTargetStyle(rs.getString("target_style"));
            order.setCount(rs.getString("count"));
            order.setSourceNo(rs.getString("source_no"));
            return order;
        });

    }

    //拣货单下架

    /**

     * 正常拣货下架：扣减实物库存和占用库存

     * storage_number -= qty（严格：必须库存充足）

     * occupy_number = GREATEST(0, occupy_number - qty)（宽容：不足时清零，不报错）

     * version + 1

     *

     * 乐观锁使用 storage_number 金额条件（而非 version 号），避免 getVersion 与 delist 非原子问题

     * occupy_number 使用 GREATEST 防止负值，避免前端 stockNumber 与 DB occupy_number 不匹配导致整条 WHERE 失效

     *

     * @param accessories  包含 flCode、storageCode、stockNumber(下架数量) 等

     * @param storage_id   库位 id（用于写流水）

     */

    public void delistStorageNumberInPicking(Accessories accessories, Integer storage_id) {
        BigDecimal qty = accessories.getStockNumber(); // 实际下架数量
        // 1. 带金额条件乐观锁的库存扣减
        String sql = "UPDATE fl_inventory_table " +
                "SET storage_number = storage_number - ?, " +
                "    occupy_number = GREATEST(0, occupy_number - ?), " +
                "    version = version + 1 " +
                "WHERE fl_code = ? " +
                "  AND storage_code = ? " +
                "  AND storage_number >= ?";
        int affected = jdbcTemplate.update(sql,
                //把原本占用的也就是 实际-超出的
                qty, accessories.getStockNumber().subtract(accessories.getExtraNumber()),
                accessories.getFlCode(),
                accessories.getStorageCode(),
                qty
        );

        if (affected == 0) {
            throw new RuntimeException("下架失败：该库位实物库存不足");
        }

        // 2. 写流水（实物下架，数量用负数）
        String flowSql = "INSERT INTO fl_inventory_flow_table " +
                "(fl_storage_id, storage_code, fl_code, storage_number, " +
                "create_time, create_operator, complete, transaction_type) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        jdbcTemplate.update(flowSql,
                storage_id,
                accessories.getStorageCode(),
                accessories.getFlCode(),
                qty.negate(),                                // 实物减少，记录负数
                accessories.getCreateTime(),
                accessories.getCreateOperator(),
                1,
                "PHYSICAL"
        );

    }

    public Accessories lockPickingDetail(Integer detailId){
        String sql = "SELECT d.complete,d.fl_picking_order_id,d.fl_code,d.storage_code,d.stock_number,m.fl_name " +
                "FROM fl_picking_order_detail_table d LEFT JOIN fl_detail_table m ON m.fl_code=d.fl_code " +
                "WHERE d.fl_picking_order_detail_id=? FOR UPDATE";
        List<Accessories> list = jdbcTemplate.query(sql, (rs, rn) -> {
            Accessories item = new Accessories();
            item.setComplete(rs.getInt("complete"));
            item.setMainId(rs.getInt("fl_picking_order_id"));
            item.setFlCode(rs.getString("fl_code"));
            item.setStorageCode(rs.getString("storage_code"));
            item.setStockNumber(rs.getBigDecimal("stock_number"));
            item.setFlName(rs.getString("fl_name"));
            return item;
        }, detailId);
        return list.isEmpty() ? null : list.get(0);
    }

    //更新拣货详情状态
    public void updatePickingDetailStatus(Accessories accessories){
        String sql = "update fl_picking_order_detail_table set complete = 1,real_number = ?,image_url = ? " +
                "where fl_picking_order_detail_id = ? and complete = 0";
        jdbcTemplate.update(sql,new Object[]{accessories.getStockNumber(),accessories.getImageUrl()
                ,accessories.getId()});
    }

    //更新拣货单状态

    public void updatePickingOrderStatus(Accessories accessories,int after,int before){
        String sql = "update fl_picking_order_table set complete = ?,start_time = ? where fl_picking_order_id = ? and complete = ?";
        jdbcTemplate.update(sql,new Object[]{after,accessories.getCreateTime(),accessories.getMainId(),before});
    }

    public void updatePickingOrderStatusEnd(Accessories accessories,int after,int before){
        String sql = "update fl_picking_order_table set complete = ?,end_time = ? where fl_picking_order_id = ? and complete = ?";
        jdbcTemplate.update(sql,new Object[]{after,accessories.getCreateTime(),accessories.getMainId(),before});
    }



    public List<Accessories> selectSourceAndOutId(Accessories accessories){
        String sql = "select fl_source_no_id,fl_out_storage_id from fl_picking_order_table where fl_picking_order_id = ?";

        return  jdbcTemplate.query(sql, new Object[]{accessories.getMainId()}, (rs, rowNum) ->{
            Accessories accessories1 = new Accessories();
            accessories1.setFatherId(rs.getInt("fl_source_no_id"));
            accessories1.setMainId(rs.getInt("fl_out_storage_id"));
            return accessories1;
        });
    }

    public List<Accessories> selectSourceAndOutIdInShip(OriginOrder originOrder){

        String sql = "select fl_source_no_id,fl_out_storage_id from fl_ship_order_table where ship_code = ?";

        return  jdbcTemplate.query(sql, new Object[]{originOrder.getShipCode()}, (rs, rowNum) ->{

            Accessories accessories1 = new Accessories();

            accessories1.setFatherId(rs.getInt("fl_source_no_id"));

            accessories1.setMainId(rs.getInt("fl_out_storage_id"));

            return accessories1;

        });



    }

    //获取版本号
    public int getVersion(Accessories accessories){
        String sql = "select version from fl_inventory_table where storage_code = ? and fl_code = ?";
        return jdbcTemplate.queryForObject(sql,new Object[]{accessories.getStorageCode(),accessories.getFlCode()},Integer.class);
    }

    //获取拣货完成订单
    public Map<String,Object> getCollectOrderList(OriginOrder originOrder,int offset){

        StringBuilder sql = new StringBuilder("select * from fl_picking_order_view where complete = 4");
        StringBuilder countSql = new StringBuilder("select count(*) from fl_picking_order_view where complete = 4");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(originOrder.getPickingNo() != null && !originOrder.getPickingNo().isEmpty()){
            sql.append(" and picking_no = ?");
            countSql.append(" and picking_no = ?");
            params.add(originOrder.getPickingNo());
            countParams.add(originOrder.getPickingNo());
        }

        if(originOrder.getOutStorageCode() != null && !originOrder.getOutStorageCode().isEmpty()){
            sql.append(" and out_storage_code = ?");
            countSql.append(" and out_storage_code = ?");
            params.add(originOrder.getOutStorageCode());
            countParams.add(originOrder.getOutStorageCode());
        }

        if(originOrder.getTargetStyle() != null && !originOrder.getTargetStyle().isEmpty()){
            sql.append(" and target_style like concat ('%',?,'%') ");
            countSql.append(" and target_style like concat ('%',?,'%') ");
            params.add(originOrder.getTargetStyle());
            countParams.add(originOrder.getTargetStyle());
        }

        if (originOrder.getCount() != null && !originOrder.getCount().isEmpty()){
            sql.append(" and count like concat ('%',?,'%') ");
            countSql.append(" and count like concat ('%',?,'%')");
            params.add(originOrder.getCount());
            countParams.add(originOrder.getCount());
        }

        if(originOrder.getSourceNo() != null && !originOrder.getSourceNo().isEmpty()){
            sql.append(" and source_no = ?");
            countSql.append(" and source_no = ?");
            params.add(originOrder.getSourceNo());
            countParams.add(originOrder.getSourceNo());
        }

        if(originOrder.getIsCollect() != null){
            sql.append(" and is_collect = ?");
            countSql.append(" and is_collect = ?");
            params.add(originOrder.getIsCollect());
            countParams.add(originOrder.getIsCollect());
        }

        if(originOrder.getStartTime() != null && !originOrder.getStartTime().isEmpty()){
            sql.append(" and create_time >= ? and create_time <= ?");
            countSql.append(" and create_time >= ? and create_time <= ?");
            params.add(originOrder.getStartTime());
            params.add(originOrder.getEndTime());
            countParams.add(originOrder.getStartTime());
            countParams.add(originOrder.getEndTime());
        }

        sql.append(" order by create_time desc limit ?,?");
        params.add(offset);
        params.add(originOrder.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);

        List<OriginOrder> list = jdbcTemplate.query(sql.toString(),params.toArray(),(rs, rowNum) ->{
            OriginOrder originOrder1 = new OriginOrder();
            originOrder1.setId(rs.getInt("fl_picking_order_id"));
            originOrder1.setFatherId(rs.getInt("fl_source_no_id"));
            originOrder1.setMainId(rs.getInt("fl_out_storage_id"));
            originOrder1.setSourceNo(rs.getString("source_no"));
            originOrder1.setPickingNo(rs.getString("picking_no"));
            originOrder1.setOutStorageCode(rs.getString("out_storage_code"));
            originOrder1.setPickingOperator(rs.getString("picking_operator"));
            originOrder1.setEndTime(rs.getString("end_time"));
            originOrder1.setIsCollect(rs.getInt("is_collect"));
            originOrder1.setCreateOperator(rs.getString("create_operator"));
            originOrder1.setCreateTime(rs.getString("create_time"));
            originOrder1.setStorageCode(rs.getString("storage_code"));
            originOrder1.setTargetStyle(rs.getString("target_style"));
            originOrder1.setCount(rs.getString("count"));
            originOrder1.setFactory(rs.getString("factory"));
            return originOrder1;

        });

        Map<String,Object> result = new HashMap<>();
        result.put("total",total);
        result.put("data",list);
        return result;
    }

    //拣货单绑定库位

    public int PickingbindStorage(Accessories accessories,Integer id){

        String sql = "insert into fl_picking_storage_table(fl_picking_order_id,storage_code,create_time,create_operator) values(?,?,?,?)";

        return jdbcTemplate.update(sql,new Object[]{id,accessories.getStorageCode(),accessories.getCreateTime(),accessories.getCreateOperator()});

    }

    public int getPickingId(Accessories accessories){

        String sql = "select fl_picking_order_id from fl_picking_order_view where picking_no = ? ";

        return jdbcTemplate.queryForObject(sql,new Object[]{accessories.getPickingNo()},Integer.class);

    }

    //生成发货单

    public int createShipOrder(Accessories accessories,String shipCode){

        String sql = "insert into fl_ship_order_table(fl_source_no_id,fl_out_storage_id,ship_code,create_time,create_operator,complete,remark) values(?,?,?,?,?,?,?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            ps.setObject(1, accessories.getFatherId());

            ps.setObject(2, accessories.getMainId());

            ps.setString(3, shipCode);

            ps.setObject(4, accessories.getCreateTime());

            ps.setObject(5, accessories.getCreateOperator());

            ps.setInt(6, 1);

            ps.setString(7, accessories.getRemark());

            return ps;

        }, keyHolder);

        return keyHolder.getKey().intValue();

    }

    public int[] insertShipDetail(List<Accessories> accessoriesList,Integer ship_id){

        String sql = "insert into fl_ship_order_detail_table(fl_ship_order_id,fl_picking_order_id,create_time,create_operator) values(?,?,?,?)";

        List<Object[]> params = new ArrayList<>();

        for (Accessories accessories : accessoriesList) {

            params.add(new Object[]{ship_id,accessories.getId(),accessories.getCreateTime(),accessories.getCreateOperator()});

        }

        return jdbcTemplate.batchUpdate(sql,params);

    }

    public int[] updatePickingStatus(List<Accessories> accessoriesList){

        String sql = "UPDATE fl_picking_order_table SET is_collect=2 WHERE fl_picking_order_id=? " +
                "AND fl_out_storage_id=? AND fl_source_no_id=? AND complete=4 AND is_collect=1";
        List<Object[]> params = new ArrayList<>();

        for (Accessories accessories : accessoriesList) {
            params.add(new Object[]{accessories.getId(), accessories.getMainId(), accessories.getFatherId()});
        }

        return jdbcTemplate.batchUpdate(sql,params);

    }

    public Map<String,Object> getDeliveryOrderList(OriginOrder originOrder,int offset){
        StringBuffer sql = new StringBuffer("select * from fl_ship_order_view where complete > 0 ");
        StringBuilder countSql = new StringBuilder("select count(*) from fl_ship_order_view where complete > 0 ");

        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();
        if(originOrder.getSourceNo() != null && !originOrder.getSourceNo().isEmpty()){
            sql.append(" and source_no = ? ");
            countSql.append(" and source_no = ? ");
            params.add(originOrder.getSourceNo());
            countParams.add(originOrder.getSourceNo());
        }

        if(originOrder.getShipCode() != null && !originOrder.getShipCode().isEmpty()){
            sql.append(" and ship_code = ? ");
            countSql.append(" and ship_code = ? ");
            params.add(originOrder.getShipCode());
            countParams.add(originOrder.getShipCode());
        }

        if(originOrder.getOutStorageCode() != null && !originOrder.getOutStorageCode().isEmpty()){
            sql.append(" and out_storage_code = ? ");
            countSql.append(" and out_storage_code = ? ");
            params.add(originOrder.getOutStorageCode());
            countParams.add(originOrder.getOutStorageCode());
        }

        if(originOrder.getTargetStyle() != null && !originOrder.getTargetStyle().isEmpty()){
            sql.append(" and target_style like concat ('%',?,'%') ");
            countSql.append(" and target_style like concat ('%',?,'%') ");
            params.add(originOrder.getTargetStyle());
            countParams.add(originOrder.getTargetStyle());
        }

        if (originOrder.getCount() != null && !originOrder.getCount().isEmpty()){
            sql.append(" and count like concat ('%',?,'%') ");
            countSql.append(" and count like concat ('%',?,'%')");
            params.add(originOrder.getCount());
            countParams.add(originOrder.getCount());
        }

        if(originOrder.getComplete() != null){
            sql.append(" and complete = ? ");
            countSql.append(" and complete = ? ");
            params.add(originOrder.getComplete());
            countParams.add(originOrder.getComplete());
        }

        if(originOrder.getStartTime() != null && !originOrder.getStartTime().isEmpty()){
            sql.append(" and create_time >= ? and create_time <= ?");
            countSql.append(" and create_time >= ? and create_time <= ?");
            params.add(originOrder.getStartTime());
            params.add(originOrder.getEndTime());
            countParams.add(originOrder.getStartTime());
            countParams.add(originOrder.getEndTime());
        }

        sql.append(" order by create_time desc, fl_ship_order_id desc limit ?,?");
        params.add(offset);
        params.add(originOrder.getPageSize());


        int total = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);

        List<OriginOrder> list = jdbcTemplate.query(sql.toString(),params.toArray(),(rs,rowNum)->{
            OriginOrder order = new OriginOrder();
            order.setId(rs.getInt("fl_ship_order_id"));
            order.setMainId(rs.getInt("fl_out_storage_id"));
            order.setFatherId(rs.getInt("fl_source_no_id"));
            order.setSourceNo(rs.getString("source_no"));
            order.setShipCode(rs.getString("ship_code"));
            order.setOutStorageCode(rs.getString("out_storage_code"));
            order.setFactory(rs.getString("factory"));
            order.setTargetStyle(rs.getString("target_style"));
            order.setCount(rs.getString("count"));
            order.setCreateTime(rs.getString("create_time"));
            order.setEndTime(rs.getString("end_time"));
            order.setCreateOperator(rs.getString("create_operator"));
            order.setComplete(rs.getInt("complete"));
            order.setRemark(rs.getString("remark"));
            order.setStorageCode(rs.getString("storage_code"));
            order.setImageUrl(rs.getString("image_url"));
            order.setLogisticsCode(rs.getString("logistics_code"));
            return order;

        });



        Map<String,Object> map = new HashMap<>();

        map.put("total",total);
        map.put("data",list);
        return map;


    }

    //pda查询发货单详细

    public List<OriginOrder> pdaGetCollectOrderList(OriginOrder originOrder){

        String sql = "select * from fl_ship_order_detail_view where fl_ship_order_id = ?";

        return jdbcTemplate.query(sql,new Object[]{originOrder.getId()},(rs,rowNum)->{
            OriginOrder order = new OriginOrder();
            order.setId(rs.getInt("fl_ship_order_id"));
            order.setPickId(rs.getInt("fl_picking_order_id"));
            order.setPickingNo(rs.getString("picking_no"));
            order.setStorageCode(rs.getString("storage_code"));
            return order;
        });

    }

    //发货单绑定库位

    public int bindStorageForDelivery(Accessories accessories){

        String sql = "update fl_ship_order_table " +
                "set storage_code = ?, collect_time = COALESCE(?, CURRENT_TIMESTAMP), complete = 2 " +
                "where fl_ship_order_id = ? and complete = 1";

        return jdbcTemplate.update(sql,new Object[]{accessories.getStorageCode(),accessories.getCreateTime(),accessories.getId()});

    }

    //验证发货单

    public int verifyShipOrder(OriginOrder originOrder){

        String sql = "select count(*) from fl_ship_order_table where ship_code = ? and complete = 2";

        return jdbcTemplate.queryForObject(sql,new Object[]{originOrder.getShipCode()},Integer.class);

    }

    public int delivery(OriginOrder originOrder){

        String sql = "update fl_ship_order_table set complete = 3 , image_url = ? , logistics_code = ? , " +
                "end_time = COALESCE(NULLIF(?, ''), CURRENT_TIMESTAMP) where ship_code = ? and complete = 2";

        return jdbcTemplate.update(sql,new Object[]{originOrder.getImageUrl(),originOrder.getLogisticsCode(),originOrder.getEndTime(),originOrder.getShipCode()});

    }

    public int confirmLogisticsCode(OriginOrder originOrder){

        String sql = "update fl_ship_order_table set logistics_code = ? where fl_ship_order_id = ?";

        return jdbcTemplate.update(sql,new Object[]{originOrder.getLogisticsCode(),originOrder.getId()});

    }

    //出库单中查询辅料拣货状态
    public List<Object> getPickingStatus(List<Accessories> accessories){
        String sql = "select * from fl_picking_order_detail_view where fl_out_storage_id = ? and fl_code = ?";
        List<Object> result = new ArrayList<>();
        for (Accessories accessory : accessories) {
            List<Accessories> list = jdbcTemplate.query(sql,new Object[]{accessory.getId(),accessory.getFlCode()},(rs,rowNum)->{
                Accessories accessories1 = new Accessories();
                accessories1.setFlCode(rs.getString("fl_code"));
                accessories1.setComplete(rs.getInt("complete"));
                accessories1.setShipComplete(rs.getInt("ship_complete"));
                return accessories1;
            });
            result.addAll(list);
        }
        return result;
    }

    //改单
    public void editSourceOrderItem(Accessories accessories){
        String sql = "update fl_source_detail_table set stock_number = ?,direct_number = ? ,mine_number = ? where fl_source_detail_id = ?";
        jdbcTemplate.update(sql,new Object[]{accessories.getStockNumber(),accessories.getDirectNumber(),accessories.getMineNumber(),accessories.getId()});
    }

    /**
     * 改单新增：根据来源明细ID查询对应的出库单ID
     */
    public Integer selectOutStorageIdBySourceDetailId(Integer sourceDetailId) {
        String sql = "SELECT o.fl_out_storage_id FROM fl_source_detail_table s " +
                "LEFT JOIN fl_out_storage_table o ON s.fl_source_no_id = o.fl_source_no_id " +
                "WHERE s.fl_source_detail_id = ?";
        List<Integer> ids = jdbcTemplate.query(sql, new Object[]{sourceDetailId},
                (rs, rowNum) -> rs.getInt("fl_out_storage_id"));
        return ids.isEmpty() ? null : ids.get(0);
    }


    /**
     * 改单新增：出库单明细新增一条记录（stockDiff > 0 时）
     */
    public boolean addOutStorageDetailForEdit(Integer outStorageId, String flCode, BigDecimal addQty) {
        String sql = "INSERT INTO fl_out_storage_detail_table (fl_out_storage_id, fl_code, stock_number, is_assign) VALUES (?, ?, ?, 0)";
        int affected = jdbcTemplate.update(sql, outStorageId, flCode, addQty);
        return affected > 0;
    }

    /**
     * 改单新增：检查该辅料是否已开始拣货
     * 直接在 fl_picking_order_detail_view 中根据 fl_source_no_id 和 fl_code 查询是否有 complete = 1 的记录
     * 注意：短拣可能导致同一 flCode 有多条拣货明细，必须全部 complete=0 才允许改单
     * @return true = 已开始拣货（存在 complete=1），不允许改单；false = 未开始，可改单
     */
    public boolean checkPickingStarted(Integer sourceNoId, String flCode) {
        String sql = "SELECT COUNT(*) FROM fl_picking_order_detail_view WHERE fl_source_no_id = ? AND fl_code = ? AND complete = 1";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, sourceNoId, flCode);
        return count != null && count > 0;
    }



    /**
     * 改单新增：stockDiff < 0 时，减少来源单明细的 stock_number
     */
    public void reduceSourceDetailStock(Integer sourceDetailId, BigDecimal stockDiff) {
        String sql = "UPDATE fl_source_detail_table SET stock_number = stock_number + ? WHERE fl_source_detail_id = ?";
        jdbcTemplate.update(sql, stockDiff, sourceDetailId);
    }

    /**
     * 改单新增：stockDiff < 0 时，减少出库单明细的 stock_number
     */
    public void reduceOutStorageDetailStock(Integer outStorageId, String flCode, BigDecimal stockDiff) {
        String sql = "UPDATE fl_out_storage_detail_table SET stock_number = stock_number + ? " +
                "WHERE fl_out_storage_id = ? AND fl_code = ?";
        jdbcTemplate.update(sql, stockDiff, outStorageId, flCode);
    }

    /**
     * 改单新增：根据 fl_source_no_id 和 fl_code 查询拣货单详细 ID
     * @return 拣货单详细 ID，未找到返回 null
     */
    public Integer selectPickingDetailId(Integer sourceNoId, String flCode) {
        String sql = "SELECT fl_picking_order_detail_id FROM fl_picking_order_detail_view WHERE fl_source_no_id = ? AND fl_code = ? AND complete = 0 LIMIT 1";
        try {
            return jdbcTemplate.queryForObject(sql, Integer.class, sourceNoId, flCode);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 改单新增：根据拣货单详细 ID 更新 stock_number
     */
    public void updatePickingDetailStockNumberById(Integer pickingDetailId, BigDecimal stockDiff) {
        String sql = "UPDATE fl_picking_order_detail_table SET stock_number = stock_number + ? WHERE fl_picking_order_detail_id = ?";
        jdbcTemplate.update(sql, stockDiff, pickingDetailId);
    }

    /**
     * 改单新增：检查是否存在多条同 flCode 的拣货记录（判断是否已作业）
     * @return true = 存在多条记录（已作业），false = 只有一条或未找到
     */
    public boolean hasMultiplePickingRecords(Integer sourceNoId, String flCode) {
        String sql = "SELECT COUNT(*) FROM fl_picking_order_detail_view WHERE fl_source_no_id = ? AND fl_code = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, sourceNoId, flCode);
        return count != null && count > 1;
    }

    /** 含禁用库位也视为已存在；锁定匹配记录供批量建库位使用。 */
    public boolean lockStorageCodeExists(String code) {
        return !jdbcTemplate.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code = ? FOR UPDATE",
                String.class, code).isEmpty();
    }

    //新增库位
    public boolean addStorage(Storage storage){
        String sql = "INSERT INTO fl_storage_table (storage_code, storage_type, belong_type, position, create_time, create_operator, complete) VALUES (?, ?, ?, ?, ?, ?, ?)";
        int affected = jdbcTemplate.update(sql, storage.getStorageCode(), storage.getStorageType(), storage.getBelongType(), storage.getPosition(), storage.getCreateTime(), storage.getCreateOperator(), 1);
        return affected > 0;
    }

    //作废来源单
    public boolean deleteSourceOrder(OriginOrder originOrder){
        String sql = "UPDATE fl_source_no_table SET complete = 0 WHERE fl_source_no_id = ?";
        int affected = jdbcTemplate.update(sql, originOrder.getId());
        return affected > 0;
    }

    //作废出库单
    public void deleteOutStorageOrder(OriginOrder originOrder){
        String sql = "UPDATE fl_out_storage_table SET complete = 0 WHERE fl_source_no_id = ?";
        jdbcTemplate.update(sql, originOrder.getFatherId());
    }

    //查询辅料库存流水
    public Map<String,Object> getInventoryFlow(Accessories accessories,Integer offset){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_inventory_flow_view WHERE complete > 0");
        StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM fl_inventory_flow_view WHERE complete > 0");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(accessories.getFlCode() != null && !accessories.getFlCode().isEmpty()){
            sql.append(" AND fl_code = ?");
            countSql.append(" AND fl_code = ?");
            params.add(accessories.getFlCode());
            countParams.add(accessories.getFlCode());
        }
        if(accessories.getFlAllName() != null && !accessories.getFlAllName().isEmpty()){
            sql.append(" AND fl_all_name like concat('%', ?, '%')");
            countSql.append(" AND fl_all_name like concat('%', ?, '%')");
            params.add(accessories.getFlAllName());
            countParams.add(accessories.getFlAllName());
        }
        if(accessories.getStorageCode() != null && !accessories.getStorageCode().isEmpty()){
            sql.append(" AND storage_code = ?");
            countSql.append(" AND storage_code = ?");
            params.add(accessories.getStorageCode());
            countParams.add(accessories.getStorageCode());
        }

        if(accessories.getTransactionType() != null && !accessories.getTransactionType().isEmpty()){
            sql.append(" AND transaction_type = ?");
            countSql.append(" AND transaction_type = ?");
            params.add(accessories.getTransactionType());
            countParams.add(accessories.getTransactionType());
        }

        sql.append(" ORDER BY create_time DESC LIMIT ?, ?");
        params.add(offset);
        params.add(accessories.getPageSize());
        System.out.println(sql.toString());
        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        List<Accessories> list = jdbcTemplate.query(sql.toString(), params.toArray(),(rs,rowNum)->{
            Accessories accessories1 = new Accessories();
            accessories1.setFlCode(rs.getString("fl_code"));
            accessories1.setFlAllName(rs.getString("fl_all_name"));
            accessories1.setStorageCode(rs.getString("storage_code"));
            accessories1.setStorageNumber(rs.getBigDecimal("storage_number"));
            accessories1.setCreateTime(rs.getString("create_time"));
            accessories1.setCreateOperator(rs.getString("create_operator"));
            accessories1.setInStorageCode(rs.getString("in_storage_code"));
            accessories1.setTransactionType(rs.getString("transaction_type"));
            return accessories1;
        });
        Map<String,Object> result = new HashMap<>();
        result.put("total",total);
        result.put("data",list);
        return result;

    }

    //解冻
    public void unfreezeInventory(Accessories accessories){
        String sql = "UPDATE fl_inventory_table SET storage_number =  ?,is_frozen = 0  WHERE fl_code = ? and storage_code = ? and is_frozen = 1";
        jdbcTemplate.update(sql,accessories.getStorageNumber(),accessories.getFlCode(),accessories.getStorageCode());
    }

    public boolean unfreezeDetail(Accessories accessories){
        String sql = "INSERT INTO fl_inventory_flow_table " +
                "(storage_code, fl_code, storage_number, create_time, create_operator, `complete`, transaction_type) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        int affected = jdbcTemplate.update(sql, accessories.getStorageCode(), accessories.getFlCode(), accessories.getExtraNumber(), accessories.getCreateTime(), accessories.getCreateOperator(), 1, "UNFROZEN");
        return affected > 0;
    }

    public void deletePickingOrder(OriginOrder originOrder){
        String sql = "UPDATE fl_picking_order_table SET complete = 0 WHERE fl_picking_order_id = ?";
        jdbcTemplate.update(sql, originOrder.getId());
    }

    public void updateOutOrderDetail(OriginOrder originOrder,List<Accessories> accessories){
        String sql = "UPDATE fl_out_storage_detail_table SET is_assign = 0 WHERE fl_out_storage_id = ? and fl_code = ? and stock_number = ?";
        for (Accessories accessory : accessories) {
            jdbcTemplate.update(sql,originOrder.getMainId(),accessory.getFlCode(),accessory.getStockNumber());
        }

    }

    public boolean shelvingPickingOrderDetail(List<Accessories> details){
        for (Accessories accessories : details) {
            if(accessories.getComplete() == 1){
                System.out.println("已拣货，请手动反架");
            }else{
                delistOccupyNumber(accessories);
            }
        }
        return true;
    }
    public void delistOccupyNumber(Accessories accessories){
        String sql = "UPDATE fl_inventory_table SET occupy_number = occupy_number - ? WHERE fl_code = ? and storage_code = ?";
        jdbcTemplate.update(sql, accessories.getStockNumber(), accessories.getFlCode(), accessories.getStorageCode());
    }



    /**
     * 重新分配库位：查询该辅料所有可用库位（未冻结、已启用、有可用库存）
     * 用于 reassignPickingItemStorage 接口
     * @param flCode 辅料编码
     * @return 可用库位列表，按可用量降序排列
     */
    public List<Accessories> queryAvailableStorageForReassign(String flCode){
        String sql = "SELECT storage_code, (storage_number - occupy_number) AS available " +
                "FROM fl_inventory_view " +
                "WHERE fl_code = ? " +
                "  AND complete = 1 " +
                "  AND is_frozen = 0 " +
                "  AND storage_type != '暂存' " +
                "  AND (storage_number - occupy_number) > 0 " +
                "ORDER BY available DESC";
        return jdbcTemplate.query(sql, new Object[]{flCode}, (rs, rowNum) -> {
            Accessories a = new Accessories();
            a.setStorageCode(rs.getString("storage_code"));
            a.setAvailableNumber(rs.getBigDecimal("available"));
            return a;
        });
    }

    /**
     * 重新分配库位：更新拣货明细的 storage_code（从 null 改为实际库位）
     * @param detailId 拣货明细 ID（fl_picking_order_detail_id）
     * @param storageCode 新分配的库位编码
     */
    public void updatePickingDetailStorageCode(Integer detailId, String storageCode){
        String sql = "UPDATE fl_picking_order_detail_table SET storage_code = ? WHERE fl_picking_order_detail_id = ? AND complete = 0";
        jdbcTemplate.update(sql, storageCode, detailId);
    }

    public List<Integer> getPickingOrderDetailId(Accessories accessories){
        String sql = "SELECT fl_picking_order_id FROM fl_ship_order_detail_table WHERE fl_ship_order_id =  ?";
        return jdbcTemplate.queryForList(sql, new Object[]{accessories.getId()}, Integer.class);
    }


    public String getSourceOrderInShip(Accessories accessories){
        String sql = "SELECT source_no FROM fl_ship_order_view WHERE fl_ship_order_id =  ?";
        return jdbcTemplate.queryForObject(sql, new Object[]{accessories.getId()}, String.class);
    }

    public Integer getOutOrderId(Accessories accessories){
        String sql = "SELECT fl_out_storage_id FROM fl_picking_order_table WHERE fl_picking_order_id =  ?";
        return jdbcTemplate.queryForObject(sql, new Object[]{accessories.getMainId()}, Integer.class);
    }

    public Integer getOutOrderIdForOrigin(Accessories accessories){
        String sql = "select fl_out_storage_id from fl_out_storage_table where fl_source_no_id = ? and complete > 0";
        return jdbcTemplate.queryForObject(sql, new Object[]{accessories.getMainId()},Integer.class);
    }

    public String getFlCode(Accessories accessories) {
        String explicitCode = accessories.getFlCode() == null ? "" : accessories.getFlCode().trim();
        if(!explicitCode.isEmpty()){
            String sql = "SELECT fl_code FROM fl_detail_table " +
                    "WHERE fl_code = ? AND fl_name = ? AND fl_type = ? AND fl_color = ? AND complete = 1";
            List<String> resultList = jdbcTemplate.query(
                    sql,
                    new Object[]{explicitCode, accessories.getFlName(), accessories.getFlType(), accessories.getFlColor()},
                    (rs, rowNum) -> rs.getString("fl_code")
            );
            return resultList.isEmpty() ? null : resultList.get(0);
        }

        // 旧调用没有显式编码时：唯一候选才解析；多供应商编码返回 null，由调用方提示而不是随机取第一条。
        List<AccessorySupplierCandidate> candidates = findActiveAccessorySupplierCandidates(
                accessories.getFlName(), accessories.getFlColor(), accessories.getFlType(), false);
        return candidates.size() == 1 ? candidates.get(0).getFlCode() : null;
    }

    public int updateOriginDetail(Accessories accessories,String flCode){
        String sql = "UPDATE fl_source_detail_table SET fl_code = ? WHERE fl_source_detail_id =  ?";
        return jdbcTemplate.update(sql, flCode,accessories.getId());
    }

    public int editSourceOrderDetail(Accessories accessories){
        String sql = "UPDATE fl_source_detail_table SET fl_name = ?,fl_color = ?, fl_type = ? WHERE fl_source_detail_id =  ?";
        return jdbcTemplate.update(sql,accessories.getFlName(),accessories.getFlColor(),accessories.getFlType(),accessories.getId());
    }

    public int deleteOutbound(Accessories accessories){
        String sql = "DELETE FROM fl_out_storage_table WHERE fl_out_storage_id =  ?";
        return jdbcTemplate.update(sql, accessories.getId());
    }

    public void updateOriginIsOut(Accessories accessories){
        String sql = "UPDATE fl_source_no_table SET is_out_no = 0 WHERE fl_source_no_id =  ?";
        jdbcTemplate.update(sql, accessories.getFatherId());
    }

    public int selectSourceOrder(OriginOrder originOrder){
        String sql = "SELECT count(*) FROM fl_source_no_table WHERE source_no = ? and complete > 0";
        return jdbcTemplate.queryForObject(sql, new Object[]{originOrder.getSourceNo()}, Integer.class);
    }

    public Map<String,Object> getStockTakeList(Accessories accessories,int offset){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_stocktaking_view WHERE disabled = 0 ");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM fl_stocktaking_view WHERE disabled = 0 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(accessories.getComplete() != null){
            sql.append(" AND complete = ?");
            countSql.append(" AND complete = ?");
            params.add(accessories.getComplete());
            countParams.add(accessories.getComplete());
        }
        if(accessories.getFlAllName() !=null && !accessories.getFlAllName().isEmpty()){
            sql.append(" AND fl_all_name like concat('%',?,'%') ");
            countSql.append(" AND fl_all_name like concat('%',?,'%') ");
            params.add(accessories.getFlAllName());
            countParams.add(accessories.getFlAllName());
        }

        sql.append(" LIMIT ?,?");
        params.add(offset);
        params.add(accessories.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), (rs,num) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("fl_stocktaking_id"));
            accessories1.setFlAllName(rs.getString("fl_all_name"));
            accessories1.setCreateTime(rs.getString("create_time"));
            accessories1.setEndTime(rs.getString("end_time"));
            accessories1.setCreateOperator(rs.getString("create_operator"));
            accessories1.setPickingOperator(rs.getString("picking_operator"));
            accessories1.setComplete(rs.getInt("complete"));
            accessories1.setRealNumber(rs.getBigDecimal("realNumber"));
            accessories1.setRemark(rs.getString("remark"));
            return accessories1;
        });
        Map<String,Object> result = new HashMap<>();
        result.put("data",data);
        result.put("total",total);
        return result;
    }

    public int insertStocktakeMaterial(String fullName, String operator) {
        // 待盘点且启用，供现有列表勾选派单。
        String sql = "INSERT INTO fl_stocktaking_table " +
                "(fl_all_name, create_operator, create_time, complete, disabled) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP, 0, 0)";
        return jdbcTemplate.update(sql, fullName, operator);
    }

    public List<Accessories> lockStocktakeTask(Integer id) {
        return jdbcTemplate.query("SELECT fl_stocktaking_id, complete FROM fl_stocktaking_table " +
                "WHERE fl_stocktaking_id = ? AND disabled = 0 FOR UPDATE", new Object[]{id}, (rs, n) -> {
            Accessories task = new Accessories();
            task.setId(rs.getInt("fl_stocktaking_id"));
            task.setComplete(rs.getInt("complete"));
            return task;
        });
    }

    public int cancelStocktakeAssignment(Integer id) {
        return jdbcTemplate.update("UPDATE fl_stocktaking_table SET complete = 0, user_id = NULL " +
                "WHERE fl_stocktaking_id = ? AND disabled = 0 AND complete = 1", id);
    }

    public int[] assignStockTake(List<Accessories> accessoriesList){
        String sql = "UPDATE fl_stocktaking_table SET user_id = ?,complete = 1 WHERE fl_stocktaking_id =  ?";
        List<Object[]> params = new ArrayList<>();
        for(Accessories accessories : accessoriesList){
            params.add(new Object[]{accessories.getUserId(),accessories.getId()});
        }
        return jdbcTemplate.batchUpdate(sql,params);
    }

    public List<Accessories> searchCheckByUserId(Accessories accessories){
        String sql = "SELECT * FROM fl_stocktaking_table WHERE user_id = ? AND complete = 1 AND disabled = 0";
        return jdbcTemplate.query(sql, new Object[]{accessories.getUserId()}, (rs,num) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("fl_stocktaking_id"));
            accessories1.setFlAllName(rs.getString("fl_all_name"));
            return accessories1;
        });
    }
    public int submitCheck(Accessories accessories){
        String sql = "UPDATE fl_inventory_table SET storage_number = ? where fl_code = ? and storage_code = ?";
        return jdbcTemplate.update(sql, accessories.getRealNumber(),accessories.getFlCode(),accessories.getStorageCode());
    }
    public int completeCheckTask(Accessories accessories){
        String sql = "UPDATE fl_stocktaking_table SET complete = 2 , end_time = ? ,realNumber = ?,remark = ? " +
                "WHERE fl_stocktaking_id = ? AND disabled = 0 AND complete = 1";
        return jdbcTemplate.update(sql, accessories.getEndTime(),accessories.getRealNumber(),accessories.getRemark(),accessories.getId());
    }

    public int updateUserStatus(Accessories accessories){
        String sql = "UPDATE user_table SET user_status = 0 WHERE user_id = ?";
        return jdbcTemplate.update(sql, accessories.getId());
    }

    public int goOffline(List<Accessories> accessories){
        if (accessories == null || accessories.isEmpty()) {
            return 0;
        }
        String sql = "UPDATE fl_out_storage_detail_table SET is_assign = 1 WHERE fl_out_storage_detail_id = ?";
        int[] results = jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                ps.setObject(1, accessories.get(i).getId());
            }
            @Override
            public int getBatchSize() {
                return accessories.size();
            }
        });
        return results.length;
    }

    public Map<String, Object> getStockTakePositionList(Accessories accessories, Integer offset){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_stocktaking_storage_view WHERE 1=1 ");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM fl_stocktaking_storage_view WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(accessories.getStorageCode() != null && !accessories.getStorageCode().isEmpty()){
            sql.append(" AND stocktaking_storage like concat('%',?,'%')");
            countSql.append(" AND stocktaking_storage like concat('%',?,'%')");
            params.add(accessories.getStorageCode());
            countParams.add(accessories.getStorageCode());
        }

        if(accessories.getComplete() != null){
            sql.append(" AND is_complete = ?");
            countSql.append(" AND is_complete = ?");
            params.add(accessories.getComplete());
            countParams.add(accessories.getComplete());
        }

        sql.append(" LIMIT ?,?");
        params.add(offset);
        params.add(accessories.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        List<Accessories> data = jdbcTemplate.query(sql.toString(), params.toArray(), (rs, num) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("stocktaking_storage_id"));
            accessories1.setStorageCode(rs.getString("stocktaking_storage"));
            accessories1.setPickingOperator(rs.getString("picking_operator"));
            accessories1.setFlCode(rs.getString("fl_code"));
            accessories1.setFlNumbers(rs.getBigDecimal("fl_number"));
            accessories1.setStorageNumber(rs.getBigDecimal("storage_number"));
            accessories1.setFlUnit(rs.getString("fl_unit"));
            accessories1.setCreateTime(rs.getString("create_time"));
            accessories1.setEndTime(rs.getString("end_time"));
            accessories1.setComplete(rs.getInt("is_complete"));
            accessories1.setFlAllName(rs.getString("fl_all_name"));
            return accessories1;
        });

        Map<String,Object> result = new HashMap<>();
        result.put("data",data);
        result.put("total",total);
        return result;
    }

    public List<Accessories> lockStocktakePositionTask(Integer id) {
        return jdbcTemplate.query("SELECT stocktaking_storage_id, stocktaking_storage, is_complete " +
                "FROM fl_stocktaking_storage_table WHERE stocktaking_storage_id = ? FOR UPDATE", new Object[]{id}, (rs, n) -> {
            Accessories task = new Accessories();
            task.setId(rs.getInt("stocktaking_storage_id"));
            task.setStorageCode(rs.getString("stocktaking_storage"));
            int complete = rs.getInt("is_complete");
            task.setComplete(rs.wasNull() ? null : complete);
            return task;
        });
    }

    public int cancelStocktakePositionAssignment(Integer id) {
        return jdbcTemplate.update("UPDATE fl_stocktaking_storage_table " +
                "SET user_id = NULL, create_time = NULL, end_time = NULL, is_complete = 0 " +
                "WHERE stocktaking_storage_id = ? AND is_complete = 1", id);
    }

    public boolean assignStockTakePosition(List<Accessories> accessories){
        String sql = "update fl_stocktaking_storage_table set user_id = ? ,create_time = ?,is_complete = 1  where stocktaking_storage_id = ?";
        String delSql = "delete from fl_stocktaking_storage_data_table where stocktaking_storage = ?";

        jdbcTemplate.batchUpdate(delSql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                ps.setObject(1, accessories.get(i).getStorageCode());

            }
            @Override
            public int getBatchSize() {
                return accessories.size();
            }
        });

        int[] results = jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                ps.setObject(1, accessories.get(i).getUserId());
                ps.setObject(2, accessories.get(i).getCreateTime());
                ps.setObject(3, accessories.get(i).getId());
            }
            @Override
            public int getBatchSize() {
                return accessories.size();
            }
        });
        return results.length == accessories.size();
    }
    public List<Accessories> searchStocktakePosition(Accessories accessories){
        StringBuilder sql = new StringBuilder("SELECT * FROM fl_stocktaking_storage_table WHERE user_id = ? and is_complete = 1");
        List<Object> params = new ArrayList<>();
        params.add(accessories.getUserId());
        if(accessories.getStorageCode() != null && !accessories.getStorageCode().isEmpty()){
            sql.append(" AND stocktaking_storage = ?");
            params.add(accessories.getStorageCode());
        }

        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, num) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("stocktaking_storage_id"));
            accessories1.setStorageCode(rs.getString("stocktaking_storage"));
            return accessories1;
        });
    }

    public int updateStockTakingStuatus(List<Accessories> accessories){
        String sql = "update fl_stocktaking_storage_table set is_complete = 2,end_time = ? " +
                "where stocktaking_storage_id = ? and stocktaking_storage = ? and is_complete = 1";
        int id = accessories.get(0).getId();
        String endTime = accessories.get(0).getEndTime();
        return jdbcTemplate.update(sql,endTime,id,accessories.get(0).getStorageCode());
    }

    public boolean submitStocktakePosition(List<Accessories> accessories){
        String sql = "insert into fl_stocktaking_storage_data_table " +
                "(stocktaking_storage,fl_code,fl_number,fl_unit,storage_number) values (?,?,?,?,?)";
        int[] results = jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                ps.setObject(1, accessories.get(i).getStorageCode());
                ps.setObject(2, accessories.get(i).getFlCode());
                ps.setObject(3, accessories.get(i).getFlNumbers());
                ps.setObject(4, accessories.get(i).getFlUnit());
                ps.setObject(5, accessories.get(i).getStorageNumber());
            }

            @Override
            public int getBatchSize() {
                return accessories.size();
            }
        });
        return results.length == accessories.size();
    }

    public boolean batchDeleteStockTakePosition(List<Accessories> accessories){
        String sql = "update fl_stocktaking_storage_table set is_frozen = 0 where stocktaking_storage = ?";
        int[] results = jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                ps.setObject(1, accessories.get(i).getStorageCode());
            }

            @Override
            public int getBatchSize() {
                return accessories.size();
            }
        });
        return results.length == accessories.size();
    }

    public int syncAccessoryToOutbound(Accessories accessories,int outId){
        String sql = "insert into fl_out_storage_detail_table set fl_out_storage_id = ? ,fl_code = ?,stock_number = ?,is_assign = ?";
        return jdbcTemplate.update(sql,outId,accessories.getFlCode(),accessories.getStockNumber(),0);
    }

    public int deleteOutboundItem(Accessories accessories){
        if(accessories.getId() == null || accessories.getFlCode() == null || accessories.getFlCode().isEmpty()){
            throw new RuntimeException("参数错误");
        }else{
            String sql = "delete from fl_out_storage_detail_table where fl_out_storage_detail_id = ? and fl_code = ?";
            return jdbcTemplate.update(sql,accessories.getId(),accessories.getFlCode());
        }

    }

    /**
     * 运营驾驶舱聚合数据。所有统计均限定为辅料系统 fl_ 表。
     */
    public Map<String, Object> getOperationDashboard(){
        Map<String, Object> dashboard = new LinkedHashMap<>();

        // 待中台出库的单可能已经 complete=6（完全发货后），也要出现在列表里方便文员确认；
        // 时效分级统计仍只统计在途单（complete < 6），避免已完成单污染时效口径
        String agingWhere = " FROM fl_source_no_table " +
                "WHERE complete > 0 AND (complete < 6 OR COALESCE(oms_out_status, 0) = 1)";
        Map<String, Object> aging = new LinkedHashMap<>();
        aging.putAll(jdbcTemplate.queryForMap(
                "SELECT SUM(CASE WHEN complete < 6 THEN 1 ELSE 0 END) AS total, " +
                        "SUM(CASE WHEN complete < 6 AND complete <> 5 AND COALESCE(is_urgent, 0) = 0 AND DATEDIFF(CURDATE(), DATE(" + TIMING_START + ")) + 1 <= 5 THEN 1 ELSE 0 END) AS healthy, " +
                        "SUM(CASE WHEN complete < 6 AND complete <> 5 AND COALESCE(is_urgent, 0) = 0 AND DATEDIFF(CURDATE(), DATE(" + TIMING_START + ")) + 1 BETWEEN 6 AND 8 THEN 1 ELSE 0 END) AS warning, " +
                        "SUM(CASE WHEN complete < 6 AND complete <> 5 AND COALESCE(is_urgent, 0) = 0 AND DATEDIFF(CURDATE(), DATE(" + TIMING_START + ")) + 1 > 8 THEN 1 ELSE 0 END) AS urgent, " +
                        "SUM(CASE WHEN complete < 6 AND complete <> 5 AND COALESCE(is_urgent, 0) = 1 THEN 1 ELSE 0 END) AS expedited, " +
                        "SUM(CASE WHEN COALESCE(oms_out_status, 0) = 1 THEN 1 ELSE 0 END) AS pendingOmsOutbound, " +
                        "SUM(CASE WHEN COALESCE(oms_out_status, 0) = 2 THEN 1 ELSE 0 END) AS omsOutboundDone, " +
                        "SUM(CASE WHEN complete = 5 THEN 1 ELSE 0 END) AS partiallyShipped " +
                        agingWhere));
        aging.put("orders", jdbcTemplate.queryForList(
                "SELECT fl_source_no_id AS id, source_no AS sourceNo, target_style AS targetStyle, factory, " +
                        "unexpected_situation AS unexpectedSituation, " +
                        "COALESCE(is_urgent, 0) AS isUrgent, " +
                        "COALESCE(oms_out_status, 0) AS omsOutStatus, " +
                        "DATE_FORMAT(oms_out_time, '%Y-%m-%d %H:%i:%s') AS omsOutTime, " +
                        "oms_out_operator AS omsOutOperator, " +
                        "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS createTime, " +
                        "DATE_FORMAT(partial_shipping_time, '%Y-%m-%d %H:%i:%s') AS partialShippingTime, " +
                        "DATE_FORMAT(CASE WHEN complete = 5 THEN partial_shipping_time ELSE " + TIMING_START + " END, " +
                        "'%Y-%m-%d %H:%i:%s') AS agingStartTime, " +
                        "CASE WHEN complete = 5 THEN " +
                        "CASE WHEN partial_shipping_time IS NULL THEN NULL " +
                        "ELSE GREATEST(DATEDIFF(CURDATE(), DATE(partial_shipping_time)) + 1, 1) END " +
                        "ELSE GREATEST(DATEDIFF(CURDATE(), DATE(" + TIMING_START + ")) + 1, 1) END AS ageDays, complete " +
                        agingWhere + " ORDER BY " +
                        "(CASE WHEN complete = 5 THEN partial_shipping_time ELSE " + TIMING_START + " END) IS NULL, " +
                        "CASE WHEN complete = 5 THEN partial_shipping_time ELSE " + TIMING_START + " END ASC, " +
                        "fl_source_no_id ASC"));
        dashboard.put("aging", aging);

        dashboard.put("today", jdbcTemplate.queryForMap(
                "SELECT " +
                        "(SELECT COUNT(*) FROM fl_source_no_table WHERE complete > 0 AND create_time >= CURDATE() AND create_time < CURDATE() + INTERVAL 1 DAY) AS newSourceOrders, " +
                        "(SELECT COUNT(*) FROM fl_out_storage_table WHERE create_time >= CURDATE() AND create_time < CURDATE() + INTERVAL 1 DAY) AS newOutboundOrders, " +
                        "(SELECT COUNT(*) FROM fl_ship_order_table WHERE create_time >= CURDATE() AND create_time < CURDATE() + INTERVAL 1 DAY) AS newShipOrders, " +
                        "(SELECT COUNT(*) FROM fl_ship_order_table WHERE collect_time >= CURDATE() AND collect_time < CURDATE() + INTERVAL 1 DAY) AS collectedOrders, " +
                        "(SELECT COUNT(*) FROM fl_ship_order_table WHERE complete = 3 AND end_time >= CURDATE() AND end_time < CURDATE() + INTERVAL 1 DAY) AS shippedOrders"));

        List<Map<String, Object>> arrivals = jdbcTemplate.queryForList(
                "SELECT fl_inventory_flow_id AS id, fl_code AS flCode, fl_all_name AS flAllName, " +
                        "storage_code AS storageCode, storage_number AS arrivalNumber, " +
                        "in_storage_code AS inStorageCode, create_operator AS createOperator, " +
                        "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS createTime " +
                        "FROM fl_inventory_flow_view " +
                        "WHERE complete > 0 AND transaction_type = 'PHYSICAL' AND storage_number > 0 " +
                        "AND in_storage_code IS NOT NULL AND TRIM(in_storage_code) <> '' " +
                        "AND create_time >= CURDATE() AND create_time < CURDATE() + INTERVAL 1 DAY " +
                        "ORDER BY create_time DESC, fl_inventory_flow_id DESC LIMIT 20");
        String shortageSql = "SELECT src.source_no AS sourceNo, src.target_style AS targetStyle, " +
                "SUM(GREATEST(COALESCE(sd.demand, 0) - COALESCE((SELECT SUM(od.stock_number) " +
                "FROM fl_out_storage_detail_table od JOIN fl_out_storage_table oo " +
                "ON oo.fl_out_storage_id = od.fl_out_storage_id " +
                "WHERE oo.fl_source_no_id = src.fl_source_no_id AND od.fl_code = sd.fl_code " +
                "AND oo.complete > 0), 0), 0)) AS missingNumber " +
                "FROM fl_source_detail_table sd " +
                "JOIN fl_source_no_table src ON src.fl_source_no_id = sd.fl_source_no_id " +
                "WHERE sd.fl_code = ? AND src.complete > 0 AND src.complete < 6 " +
                "AND COALESCE(sd.demand, 0) > COALESCE((SELECT SUM(od.stock_number) " +
                "FROM fl_out_storage_detail_table od JOIN fl_out_storage_table oo " +
                "ON oo.fl_out_storage_id = od.fl_out_storage_id " +
                "WHERE oo.fl_source_no_id = src.fl_source_no_id AND od.fl_code = sd.fl_code " +
                "AND oo.complete > 0), 0) " +
                "GROUP BY src.fl_source_no_id, src.source_no, src.target_style " +
                "ORDER BY COALESCE(src.plan_order_date, src.schedule_time, src.create_time) ASC, "
                        + "src.fl_source_no_id ASC LIMIT 8";
        for(Map<String, Object> arrival : arrivals){
            arrival.put("shortageOrders", jdbcTemplate.queryForList(shortageSql, arrival.get("flCode")));
        }
        dashboard.put("arrivals", arrivals);

        Map<String, Object> stocktake = new LinkedHashMap<>();
        Map<String, Object> accessory = new LinkedHashMap<>();
        accessory.putAll(jdbcTemplate.queryForMap(
                "SELECT " +
                        "SUM(CASE WHEN complete = 0 THEN 1 ELSE 0 END) AS pending, " +
                        "SUM(CASE WHEN complete = 1 THEN 1 ELSE 0 END) AS inProgress, " +
                        "SUM(CASE WHEN complete = 2 THEN 1 ELSE 0 END) AS completed, " +
                        "SUM(CASE WHEN complete = 2 AND end_time >= CURDATE() AND end_time < CURDATE() + INTERVAL 1 DAY THEN 1 ELSE 0 END) AS todayCompleted " +
                        "FROM fl_stocktaking_table WHERE disabled = 0"));
        accessory.put("todayDetails", jdbcTemplate.queryForList(
                "SELECT fl_all_name AS flAllName, realNumber, remark, " +
                        "DATE_FORMAT(end_time, '%Y-%m-%d %H:%i:%s') AS endTime " +
                        "FROM fl_stocktaking_table WHERE disabled = 0 AND complete = 2 " +
                        "AND end_time >= CURDATE() AND end_time < CURDATE() + INTERVAL 1 DAY " +
                        "ORDER BY end_time DESC, fl_stocktaking_id DESC"));
        stocktake.put("accessory", accessory);

        Map<String, Object> position = new LinkedHashMap<>();
        position.putAll(jdbcTemplate.queryForMap(
                "SELECT " +
                        "SUM(CASE WHEN is_complete = 0 THEN 1 ELSE 0 END) AS pending, " +
                        "SUM(CASE WHEN is_complete = 1 THEN 1 ELSE 0 END) AS inProgress, " +
                        "SUM(CASE WHEN is_complete = 2 THEN 1 ELSE 0 END) AS completed, " +
                        "SUM(CASE WHEN is_complete = 2 AND end_time >= CURDATE() AND end_time < CURDATE() + INTERVAL 1 DAY THEN 1 ELSE 0 END) AS todayCompleted " +
                        "FROM fl_stocktaking_storage_table"));
        List<Map<String, Object>> positionTodayDetails = jdbcTemplate.queryForList(
                "SELECT s.stocktaking_storage AS storageCode, " +
                        "COUNT(CASE WHEN d.fl_code IS NOT NULL AND d.fl_code <> '' THEN 1 END) AS itemCount, " +
                        "SUM(CASE WHEN d.fl_code IS NOT NULL AND d.fl_code <> '' " +
                        "AND COALESCE(d.fl_number, 0) <> COALESCE(d.storage_number, 0) THEN 1 ELSE 0 END) AS differenceItemCount, " +
                        "DATE_FORMAT(s.end_time, '%Y-%m-%d %H:%i:%s') AS endTime " +
                        "FROM fl_stocktaking_storage_table s " +
                        "LEFT JOIN fl_stocktaking_storage_data_table d ON d.stocktaking_storage = s.stocktaking_storage " +
                        "WHERE s.is_complete = 2 " +
                        "AND s.end_time >= CURDATE() AND s.end_time < CURDATE() + INTERVAL 1 DAY " +
                        "GROUP BY s.stocktaking_storage_id, s.stocktaking_storage, s.end_time " +
                        "ORDER BY s.end_time DESC, s.stocktaking_storage_id DESC");
        String positionAccessorySql = "SELECT d.fl_code AS flCode, " +
                "COALESCE(f.fl_all_name, d.fl_code) AS flAllName, " +
                "d.storage_number AS systemNumber, d.fl_number AS realNumber, d.fl_unit AS flUnit " +
                "FROM fl_stocktaking_storage_data_table d " +
                "LEFT JOIN fl_detail_table f ON f.fl_code = d.fl_code " +
                "WHERE d.stocktaking_storage = ? AND d.fl_code IS NOT NULL AND d.fl_code <> '' " +
                "ORDER BY COALESCE(f.fl_all_name, d.fl_code), d.fl_code";
        for(Map<String, Object> detail : positionTodayDetails){
            detail.put("accessories", jdbcTemplate.queryForList(positionAccessorySql, detail.get("storageCode")));
        }
        position.put("todayDetails", positionTodayDetails);
        stocktake.put("position", position);
        dashboard.put("stocktake", stocktake);

        return dashboard;
    }

    public List<Map<String, Object>> getUnfinishedShippingOrdersForDailyPush(){
        String sql = "SELECT source_no AS sourceNo, target_style AS targetStyle, factory, complete, " +
                "unexpected_situation AS unexpectedSituation, " +
                "COALESCE(is_urgent, 0) AS isUrgent, " +
                "DATE_FORMAT(" + TIMING_START + ", '%Y-%m-%d %H:%i:%s') AS planOrderDate, " +
                "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS createTime, " +
                "DATE_FORMAT(partial_shipping_time, '%Y-%m-%d %H:%i:%s') AS partialShippingTime, " +
                "CASE WHEN complete = 5 THEN " +
                "CASE WHEN partial_shipping_time IS NULL THEN NULL " +
                "ELSE GREATEST(DATEDIFF(CURDATE(), DATE(partial_shipping_time)) + 1, 1) END " +
                "WHEN " + TIMING_START + " IS NULL THEN NULL " +
                "ELSE GREATEST(DATEDIFF(CURDATE(), DATE(" + TIMING_START + ")) + 1, 1) END AS ageDays " +
                "FROM fl_source_no_table " +
                "WHERE complete > 0 AND complete < 6 " +
                "ORDER BY (CASE WHEN complete = 5 THEN partial_shipping_time ELSE " + TIMING_START + " END) IS NULL, " +
                "CASE WHEN complete = 5 THEN partial_shipping_time ELSE " + TIMING_START + " END ASC, " +
                "fl_source_no_id ASC";
        return jdbcTemplate.queryForList(sql);
    }

    public boolean lockActiveSourceOrderForShipping(Integer sourceNoId){
        String sql = "SELECT fl_source_no_id FROM fl_source_no_table " +
                "WHERE fl_source_no_id = ? AND complete > 0 AND complete < 6 FOR UPDATE";
        return !jdbcTemplate.queryForList(sql, sourceNoId).isEmpty();
    }

    /**
     * 发货后（部分发货 / 完全发货 / PDA 发货）置为「待中台出库」：
     * 文员需要到 OMS 完成库存发货后，再回本系统确认。
     * 会清掉上一次的确认记录（下一批货发出后重新走一遍）。
     */
    public int markOmsOutPending(Integer sourceNoId){
        return jdbcTemplate.update("UPDATE fl_source_no_table SET oms_out_status = 1, "
                + "oms_out_time = NULL, oms_out_operator = NULL WHERE fl_source_no_id = ?", sourceNoId);
    }

    /** 确认已中台出库：只有处于「待中台出库」状态才可以确认。 */
    public int confirmOmsOutbound(Integer sourceNoId, String operator){
        String sql = "UPDATE fl_source_no_table SET oms_out_status = 2, "
                + "oms_out_time = CURRENT_TIMESTAMP, oms_out_operator = ? "
                + "WHERE fl_source_no_id = ? AND COALESCE(oms_out_status, 0) = 1";
        return jdbcTemplate.update(sql, operator, sourceNoId);
    }

    /** 中台出库状态：0 未发货 / 1 待中台出库 / 2 已中台出库。 */
    public int getOmsOutStatus(Integer sourceNoId){
        if(sourceNoId == null) return 0;
        List<Integer> list = jdbcTemplate.query(
                "SELECT COALESCE(oms_out_status, 0) FROM fl_source_no_table WHERE fl_source_no_id = ?",
                new Object[]{sourceNoId}, (rs, rowNum) -> rs.getInt(1));
        return list.isEmpty() ? 0 : list.get(0);
    }

    /** 生产单当前状态值（0~6），不存在时返回 null。 */
    public Integer getSourceOrderComplete(Integer sourceNoId){
        if(sourceNoId == null) return null;
        List<Integer> list = jdbcTemplate.query(
                "SELECT complete FROM fl_source_no_table WHERE fl_source_no_id = ?",
                new Object[]{sourceNoId}, (rs, rowNum) -> rs.getInt(1));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 待中台出库数量：已经发货、但还没在 OMS 完成库存发货并确认的单。 */
    public int countPendingOmsOutbound(){
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fl_source_no_table WHERE COALESCE(oms_out_status, 0) = 1",
                Integer.class);
        return count == null ? 0 : count;
    }

    public boolean lockPartiallyPickedSourceOrderForShipping(Integer sourceNoId){
        String sql = "SELECT src.fl_source_no_id FROM fl_source_no_table src " +
                "WHERE src.fl_source_no_id = ? AND src.complete = 3 " +
                "AND EXISTS (SELECT 1 FROM fl_picking_order_table p " +
                "WHERE p.fl_source_no_id = src.fl_source_no_id AND p.complete > 0) " +
                "AND NOT EXISTS (SELECT 1 FROM fl_picking_order_table p " +
                "WHERE p.fl_source_no_id = src.fl_source_no_id " +
                "AND p.complete > 0 AND p.complete <> 4) FOR UPDATE";
        return !jdbcTemplate.queryForList(sql, sourceNoId).isEmpty();
    }

    public int countCompletedPickingOrders(Integer sourceNoId){
        String sql = "SELECT COUNT(*) FROM fl_picking_order_table " +
                "WHERE fl_source_no_id = ? AND complete = 4";
        return jdbcTemplate.queryForObject(sql, new Object[]{sourceNoId}, Integer.class);
    }

    public int markSourceOrderPartiallyShipped(Integer sourceNoId){
        jdbcTemplate.update("UPDATE fl_out_storage_table SET complete = 5 " +
                "WHERE fl_source_no_id = ? AND complete > 0 AND complete < 5", sourceNoId);
        String sql = "UPDATE fl_source_no_table " +
                "SET complete = 5, partial_shipping_time = COALESCE(partial_shipping_time, CURRENT_TIMESTAMP) " +
                "WHERE fl_source_no_id = ? AND complete = 3";
        return jdbcTemplate.update(sql, sourceNoId);
    }

    public int markPendingOutboundDetailsOffline(Integer sourceNoId){
        String sql = "UPDATE fl_out_storage_detail_table d " +
                "JOIN fl_out_storage_table o ON o.fl_out_storage_id = d.fl_out_storage_id " +
                "SET d.is_assign = 1 " +
                "WHERE o.fl_source_no_id = ? AND o.complete > 0 " +
                "AND d.is_assign = 0 AND d.stock_number > 0";
        return jdbcTemplate.update(sql, sourceNoId);
    }

    public int completeSourceOrderForShipping(Integer sourceNoId){
        String sql = "UPDATE fl_source_no_table SET complete = 6, " +
                "complete_shipping_time = COALESCE(complete_shipping_time, CURRENT_TIMESTAMP) " +
                "WHERE fl_source_no_id = ? AND complete > 0 AND complete < 6";
        return jdbcTemplate.update(sql, sourceNoId);
    }

    public int recordSourcePartialShippingTimeFromShipOrder(Integer sourceNoId, String shipCode){
        String sql = "UPDATE fl_source_no_table src " +
                "JOIN fl_ship_order_table ship ON ship.fl_source_no_id = src.fl_source_no_id " +
                "AND ship.ship_code = ? " +
                "SET src.partial_shipping_time = COALESCE(src.partial_shipping_time, " +
                "ship.end_time, CURRENT_TIMESTAMP) " +
                "WHERE src.fl_source_no_id = ? AND src.complete = 5";
        return jdbcTemplate.update(sql, shipCode, sourceNoId);
    }

    public int recordSourceCompleteShippingTimeFromShipOrder(Integer sourceNoId, String shipCode){
        String sql = "UPDATE fl_source_no_table src " +
                "JOIN fl_ship_order_table ship ON ship.fl_source_no_id = src.fl_source_no_id " +
                "AND ship.ship_code = ? " +
                "SET src.complete_shipping_time = COALESCE(src.complete_shipping_time, " +
                "ship.end_time, CURRENT_TIMESTAMP) " +
                "WHERE src.fl_source_no_id = ? AND src.complete = 6";
        return jdbcTemplate.update(sql, shipCode, sourceNoId);
    }

    public int completeOutboundOrdersForShipping(Integer sourceNoId){
        String sql = "UPDATE fl_out_storage_table SET complete = 6 " +
                "WHERE fl_source_no_id = ? AND complete > 0 AND complete < 6";
        return jdbcTemplate.update(sql, sourceNoId);
    }

    public int completePickingOrdersForShipping(Integer sourceNoId){
        String sql = "UPDATE fl_picking_order_table " +
                "SET complete = 4, end_time = COALESCE(end_time, CURRENT_TIMESTAMP) " +
                "WHERE fl_source_no_id = ? AND complete > 0 AND complete < 4";
        return jdbcTemplate.update(sql, sourceNoId);
    }

    public int completeShipOrdersForShipping(Integer sourceNoId){
        String sql = "UPDATE fl_ship_order_table " +
                "SET complete = 3, collect_time = COALESCE(collect_time, CURRENT_TIMESTAMP), " +
                "end_time = COALESCE(end_time, CURRENT_TIMESTAMP) " +
                "WHERE fl_source_no_id = ? AND complete > 0 AND complete < 3";
        return jdbcTemplate.update(sql, sourceNoId);
    }

    /**
     * 查询主订单状态所需的子单据事实。只统计未禁用且数量大于 0 的业务记录。
     */
    public Map<String, Object> getOrderStatusFacts(Integer outStorageId){
        String sql = "SELECT " +
                "(SELECT COUNT(*) FROM fl_out_storage_detail_table d " +
                " WHERE d.fl_out_storage_id = ? AND d.stock_number > 0) AS positive_detail_count, " +
                "(SELECT COUNT(*) FROM fl_out_storage_detail_table d " +
                " WHERE d.fl_out_storage_id = ? AND d.stock_number > 0 AND d.is_assign = 0) AS pending_detail_count, " +
                "(SELECT COUNT(*) FROM fl_picking_order_table p " +
                " WHERE p.fl_out_storage_id = ? AND p.complete > 0) AS active_picking_count, " +
                "(SELECT COUNT(*) FROM fl_picking_order_table p " +
                " WHERE p.fl_out_storage_id = ? AND p.complete IN (2,3)) AS started_picking_count, " +
                "(SELECT COUNT(*) FROM fl_picking_order_table p " +
                " WHERE p.fl_out_storage_id = ? AND p.complete IN (1,2,3)) AS unfinished_picking_count, " +
                "(SELECT COUNT(*) FROM fl_picking_order_table p " +
                " WHERE p.fl_out_storage_id = ? AND p.complete = 4) AS completed_picking_count, " +
                "(SELECT COUNT(*) FROM fl_ship_order_table s " +
                " WHERE s.fl_out_storage_id = ? AND s.complete = 3) AS shipped_order_count, " +
                "(SELECT COUNT(*) FROM fl_out_storage_table o " +
                " JOIN fl_source_no_table src ON src.fl_source_no_id = o.fl_source_no_id " +
                " WHERE o.fl_out_storage_id = ? AND src.complete = 5 " +
                " AND src.partial_shipping_time IS NOT NULL) AS manual_partial_shipping_count, " +
                "(SELECT COUNT(*) FROM fl_picking_order_table p " +
                " WHERE p.fl_out_storage_id = ? AND p.complete > 0 " +
                " AND NOT EXISTS (SELECT 1 FROM fl_ship_order_detail_table sd " +
                " JOIN fl_ship_order_table s ON s.fl_ship_order_id = sd.fl_ship_order_id AND s.complete = 3 " +
                " WHERE sd.fl_picking_order_id = p.fl_picking_order_id)) AS unshipped_picking_count";
        return jdbcTemplate.queryForMap(sql,
                outStorageId,
                outStorageId,
                outStorageId,
                outStorageId,
                outStorageId,
                outStorageId,
                outStorageId,
                outStorageId,
                outStorageId);
    }

    /**
     * 同步生产单和出库单状态。complete=0 的已禁用订单不会被重新启用。
     */
    public void updateOrderStatus(Integer sourceNoId, Integer outStorageId, int status){
        String outSql = "UPDATE fl_out_storage_table SET complete = ? " +
                "WHERE fl_out_storage_id = ? AND complete > 0";
        String sourceSql = "UPDATE fl_source_no_table SET complete = ? " +
                "WHERE fl_source_no_id = ? AND complete > 0";
        jdbcTemplate.update(outSql, status, outStorageId);
        jdbcTemplate.update(sourceSql, status, sourceNoId);
    }

    public List<Accessories> selectSourceAndOutIdsByDetailIds(List<Accessories> details){
        if(details == null || details.isEmpty()){
            return Collections.emptyList();
        }
        List<Integer> ids = details.stream()
                .filter(Objects::nonNull)
                .map(Accessories::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if(ids.isEmpty()){
            return Collections.emptyList();
        }
        String sql = "SELECT DISTINCT o.fl_source_no_id, d.fl_out_storage_id " +
                "FROM fl_out_storage_detail_table d " +
                "JOIN fl_out_storage_table o ON o.fl_out_storage_id = d.fl_out_storage_id " +
                "WHERE d.fl_out_storage_detail_id IN (:ids)";
        return namedParameterJdbcTemplate.query(sql,
                new MapSqlParameterSource("ids", ids),
                (rs, rowNum) -> {
                    Accessories ref = new Accessories();
                    ref.setFatherId(rs.getInt("fl_source_no_id"));
                    ref.setMainId(rs.getInt("fl_out_storage_id"));
                    return ref;
                });
    }

    public Accessories selectSourceAndOutIdByDetailId(Integer detailId){
        String sql = "SELECT o.fl_source_no_id, d.fl_out_storage_id " +
                "FROM fl_out_storage_detail_table d " +
                "JOIN fl_out_storage_table o ON o.fl_out_storage_id = d.fl_out_storage_id " +
                "WHERE d.fl_out_storage_detail_id = ?";
        List<Accessories> refs = jdbcTemplate.query(sql, new Object[]{detailId}, (rs, rowNum) -> {
            Accessories ref = new Accessories();
            ref.setFatherId(rs.getInt("fl_source_no_id"));
            ref.setMainId(rs.getInt("fl_out_storage_id"));
            return ref;
        });
        return refs.isEmpty() ? null : refs.get(0);
    }



}

