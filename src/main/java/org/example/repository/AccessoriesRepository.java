package org.example.repository;

import com.sun.org.apache.regexp.internal.RE;
import org.example.DTO.PickingListDTO;
import org.example.model.*;
import org.example.service.BatchNoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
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



    public List<Accessories> searchName(String flName) {

        String sql = "SELECT * FROM fl_detail_table WHERE complete = 1 and fl_name LIKE CONCAT('%', ?, '%')";

        return jdbcTemplate.query(sql, new Object[]{flName}, ((rs, rowNum) -> {
            Accessories accessories = new Accessories();
            accessories.setFlAllName(rs.getString("fl_all_name"));
            accessories.setFlName(rs.getString("fl_name"));
            accessories.setFlType(rs.getString("fl_type"));
            accessories.setFlColor(rs.getString("fl_color"));
            return accessories;
        }));

    }



    public String searchCode(String flName) {

        String sql = "SELECT fl_code FROM fl_detail_table WHERE fl_all_name = ?";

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

        if (accessories.getFlName() != null && !accessories.getFlName().isEmpty()) {
            sql.append(" AND fl_all_name LIKE CONCAT('%', ?, '%')");
            countSql.append(" AND fl_all_name LIKE CONCAT('%', ?, '%')");
            params.add(accessories.getFlName());
            countParams.add(accessories.getFlName());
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



    public int addFlDetail(Accessories accessories){

        String sql = "INSERT INTO fl_detail_table (fl_code, fl_all_name, fl_name, fl_type, fl_color, fl_unit,complete) VALUES (?, ?, ?, ?, ?, ?,?)";

        String fl_all_name = accessories.getFlName() + accessories.getFlColor() + accessories.getFlType()  ;

        return jdbcTemplate.update(sql, accessories.getFlCode(), fl_all_name, accessories.getFlName(), accessories.getFlType(), accessories.getFlColor(), accessories.getFlUnit(),1);

    }



    public int selectUser(String userName){
        String sql = "SELECT COUNT(*) FROM user_table WHERE user_name = ? and user_status = 1";
        return jdbcTemplate.queryForObject(sql, new Object[]{userName}, Integer.class);
    }

    public int Register(String userName, String password , String nickName,String createTime){
        String sql = "INSERT INTO user_table (user_name, user_pwd ,nick_name , user_status, create_time) VALUES (?, ? ,? ,? ,?)";
        return jdbcTemplate.update(sql, userName, password, nickName, 1,createTime);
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
        StringBuilder sql = new StringBuilder("SELECT * FROM user_table WHERE user_status = 1");
        StringBuilder count = new StringBuilder("SELECT COUNT(*) FROM user_table WHERE user_status = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();
        if (user.getNickName() != null && !user.getNickName().isEmpty()) {
            sql.append(" AND nick_name LIKE CONCAT('%', ?, '%')");
            count.append(" AND nick_name LIKE CONCAT('%', ?, '%')");
            params.add(user.getNickName());
            countParams.add(user.getNickName());
        }

        sql.append(" LIMIT ?, ?");
        params.add(offset);
        params.add(user.getPageSize());
        Map<String,Object> response = new HashMap<>();
        List<User> userList = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {
            User user1 = new User();
            user1.setId(rs.getInt("user_id"));
            user1.setUserName(rs.getString("user_name"));
            user1.setNickName(rs.getString("nick_name"));
            user1.setUserStatus(rs.getInt("user_status"));
            user1.setCreateTime(rs.getString("create_time"));
            return user1;
        }));

        int total = jdbcTemplate.queryForObject(count.toString(), countParams.toArray(), Integer.class);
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

        StringBuilder sql = new StringBuilder("SELECT * FROM fl_storage_table WHERE 1=1");

        StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM fl_storage_table WHERE 1=1");

        List<Object> params = new ArrayList<>();

        List<Object> countParams = new ArrayList<>();



        sql.append(" LIMIT ?, ?");

        params.add(offset);

        params.add(storage.getPageSize());



        List<Storage> data = jdbcTemplate.query(sql.toString(), params.toArray(), ((rs, rowNum) -> {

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

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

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
        String sql = "select * from fl_out_storage_detail_view where fl_code = ? and is_assign = 0 and complete > 0 and stock_number > 0 ";
        return jdbcTemplate.query(sql,new Object[]{accessories.getFlCode()}, ((rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setStorageCode(rs.getString("source_no"));
            accessories1.setCreateTime(rs.getString("create_time"));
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

    public int insertAccessoriesFlow(Accessories accessories,Integer storage_id){
        String sql = "insert into fl_inventory_flow_table (fl_code,storage_code,storage_number,create_operator,create_time,complete,fl_in_storage_id,fl_storage_id) values (?,?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, accessories.getFlCode(), accessories.getStorageCode(), accessories.getStorageNumber(), accessories.getCreateOperator(), accessories.getCreateTime(),1,accessories.getId(),storage_id);
    }

    public int insertAccessoriesFlowStockTake(Accessories accessories){
        String sql = "insert into fl_inventory_flow_table (fl_code,storage_code,storage_number,create_operator,create_time,complete,transaction_type) values (?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql, accessories.getFlCode(), accessories.getStorageCode(), accessories.getRealNumber().subtract(accessories.getStorageNumber()), accessories.getCreateOperator(), accessories.getCreateTime(),1,"STOCKTAKE");
    }

    public int selectInStorageCode(Accessories accessories){

        String sql = "select count(*) from fl_in_storage_table where in_storage_code = ? and complete = 1";

        return jdbcTemplate.queryForObject(sql, new Object[]{accessories.getInStorageCode()},Integer.class);

    }

    public int insertInStorageCode(Accessories accessories){

        String sql = "insert into fl_in_storage_table (in_storage_code,create_operator,create_time,complete) values (?,?,?,?)";

        return jdbcTemplate.update(sql, accessories.getInStorageCode(), accessories.getCreateOperator(), accessories.getCreateTime(),1);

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

    //面料上架查询是否存在
    public List<Fabric> selectFabricStorageData(Fabric fabric){

        String sql = "select * from fabric_box_table where fabric_code = ? limit 1";
        return jdbcTemplate.query(sql, new Object[]{fabric.getFabricCode()}, ((rs, rowNum) -> {
            Fabric fabric1 = new Fabric();
            fabric1.setFabricBoxCode(rs.getString("fabric_box_code"));
            fabric1.setComplete(rs.getInt("complete"));
            return fabric1;
        }));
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

    //面料下架

    public int fabricDelist(Fabric fabric){

        String sql = "update fabric_box_table set complete = 0 where fabric_code = ? limit 1";

        return jdbcTemplate.update(sql, fabric.getFabricCode());

    }





    //面料重量更新

    public int fabricUpdate(Fabric fabric){

        String sql = "update fabric_table set fabric_weight = ?, fabric_unit = ? where fabric_code = ? limit 1";

        return jdbcTemplate.update(sql, fabric.getFabricWeight(),fabric.getFabricUnit(), fabric.getFabricCode());

    }

    //更新面料重量流水流水

    public int insertFabricFlow(Fabric fabric){

        String sql = "insert into fabric_flow_table (fabric_code,operator_weight,create_operator,create_time) values (?,?,?,?)";

        return jdbcTemplate.update(sql, fabric.getFabricCode(), fabric.getFabricWeight(), fabric.getCreateOperator(), fabric.getCreateTime());

    }

    //查询辅料库位库存
    public Map<String, Object> searchFlInventoryData(Accessories accessories, int offset , int pageSize){
        StringBuilder sql = new StringBuilder("select * from fl_inventory_view where complete = 1");
        StringBuilder countSql = new StringBuilder("select count(*) from fl_inventory_view where complete = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if (accessories.getFlCode() != null && !accessories.getFlCode().isEmpty()) {
            sql.append(" and fl_code = ?");
            countSql.append(" and fl_code = ?");
            params.add(accessories.getFlCode());
            countParams.add(accessories.getFlCode());
        }

        if (accessories.getStorageCode() != null && !accessories.getStorageCode().isEmpty()) {
            sql.append(" and storage_code = ?");
            countSql.append(" and storage_code = ?");
            params.add(accessories.getStorageCode());
            countParams.add(accessories.getStorageCode());
        }

        if (accessories.getFlAllName() != null && !accessories.getFlAllName().isEmpty()) {
            sql.append(" and fl_all_name like ?");
            countSql.append(" and fl_all_name like ?");
            params.add("%" + accessories.getFlAllName() + "%");
            countParams.add("%" + accessories.getFlAllName() + "%");
        }

        if(accessories.getIsFrozen() != null){
            sql.append(" and is_frozen = ?");
            countSql.append(" and is_frozen = ?");
            params.add(accessories.getIsFrozen());
            countParams.add(accessories.getIsFrozen());
        }

        sql.append(" and storage_number > 0");
        countSql.append(" and storage_number > 0");

        sql.append(" limit ?,?");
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
            accessories1.setComplete(rs.getInt("complete"));
            return accessories1;
        }));

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        Map<String, Object> result = new HashMap<>();
        result.put("data", list);
        result.put("total", total);
        return result;
    }

    //查询面料库位库存

    public Map<String, Object> searchMlInventoryData(Accessories accessories, int offset ,int pageSize){

        StringBuilder sql = new StringBuilder("select * from fabric_inventory_view where complete = 1");

        StringBuilder countSql = new StringBuilder("select count(*) from fabric_inventory_view where complete = 1");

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

        jdbcTemplate.update(sql, code, fabric.getFabricName(), fabric.getFabricSpec(), fabric.getFabricColor(), fabric.getVatNo(), fabric.getFabricWeight(), fabric.getFabricWidth(),fabric.getCreateTime(), 1,fabric.getFabricUnit());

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

    public int updateFlBase(Accessories accessories){
        String sql = "update fl_detail_table set fl_name = ?,fl_color = ?,fl_type = ?,fl_all_name = ?,fl_unit = ? where fl_code = ?";
        return jdbcTemplate.update(sql,accessories.getFlName(),accessories.getFlColor(),accessories.getFlType(),accessories.getFlName()+accessories.getFlColor()+accessories.getFlType(),accessories.getFlUnit(),accessories.getFlCode());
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
                "    b.create_time\n" +
                "from fl_inventory_flow_table b\n" +
                "join fl_detail_table a on b.fl_code = a.fl_code\n" +
                "where b.fl_in_storage_id = ? and b.complete > 0";

        return jdbcTemplate.query(sql, new Object[]{accessories.getId()}, (rs, rowNum) -> {
            Accessories accessories1 = new Accessories();
            accessories1.setId(rs.getInt("fl_inventory_flow_id"));
            accessories1.setFlCode(rs.getString("fl_code"));
            accessories1.setFlAllName(rs.getString("fl_all_name"));
            accessories1.setStorageNumber(rs.getBigDecimal("storage_number"));
            accessories1.setStorageCode(rs.getString("storage_code"));
            accessories1.setCreateTime(rs.getString("create_time"));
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

        String sql = "select in_storage_code from fl_in_storage_table where complete = 2";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Accessories accessories1 = new Accessories();

            accessories1.setInStorageCode(rs.getString("in_storage_code"));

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

        String sql = "insert into fl_source_no_table (source_no,target_style,count,factory,remark,create_time,create_operator,complete,is_out_no) values (?,?,?,?,?,?,?,?,?)";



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

            ps.setInt(8, 1);

            ps.setInt(9, 0);

            return ps;

        }, keyHolder);



        return keyHolder.getKey().intValue();

    }

    public int insertSourceOrderDetail(OriginOrder originOrder,Integer id){
        String sql = "insert into fl_source_detail_table (fl_source_no_id,fl_code,fl_name,fl_color,fl_type,demand,stock_number,direct_number,mine_number) values (?,?,?,?,?,?,?,?,?)";
        String selectCodeSql = "select fl_code from fl_detail_table where fl_name = ? and fl_color = ? and fl_type = ? and complete = 1";
        List<Accessories> list = originOrder.getAccessoriesList();
        for(Accessories accessories : list){
            List<Accessories> accessoriesList = jdbcTemplate.query(selectCodeSql, new Object[]{accessories.getFlName(),accessories.getFlColor(),accessories.getFlType()},((rs, rowNum) -> {
                accessories.setFlCode(rs.getString("fl_code"));
                return accessories;
            }));
            String fl_code = "";
            if(!accessoriesList.isEmpty()){
                fl_code = accessoriesList.get(0).getFlCode();  // 查到了使用查询结果
            }else{
                fl_code = "";  // 没查到设为空字符串
            }
            jdbcTemplate.update(sql,id,fl_code,accessories.getFlName(),accessories.getFlColor(),accessories.getFlType(),accessories.getDemand(),accessories.getStockNumber(),accessories.getDirectNumber(),accessories.getMineNumber());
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

        sql.append(" order by create_time desc limit ?,?");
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
            order.setCreateTime(rs.getString("create_time"));
            order.setCreateOperator(rs.getString("create_operator"));
            order.setComplete(rs.getInt("complete"));
            order.setIsOutNo(rs.getInt("is_out_no"));
            return order;
        }));

        Map<String,Object> map = new HashMap<>();
        map.put("total",total);
        map.put("data",list);
        return map;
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
            return accessories;

        }));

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
        String sql = "insert into fl_out_storage_detail_table (fl_out_storage_id, fl_code,stock_number,is_assign) values (?,?,?,?)";

        List<Accessories> accessoriesList = getSourceOrderDetail(originOrder);
        for (Accessories accessories : accessoriesList) {
            jdbcTemplate.update(sql, out_id, accessories.getFlCode(), accessories.getStockNumber(),0);
        }
        return 1;
    }

    public int updateSourceOrderStatus(Integer id) {
        String sql = "update fl_source_no_table set is_out_no = 1 where fl_source_no_id = ?";
        return jdbcTemplate.update(sql, new Object[]{id});
    }

    public int getSourceOrderStatus(Integer id) {
        String sql = "select is_out_no from fl_source_no_table where fl_source_no_id = ?";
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

        sql.append(" order by create_time desc limit ?,? ");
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
            return accessories1;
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

        String sql = "select * from fl_picking_order_detail_view where fl_picking_order_id = ?";

        return jdbcTemplate.query(sql, new Object[]{originOrder.getId()}, (rs, rowNum) -> {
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

    public Integer selectDetailCompleteForUpdate(Integer detailId){
        String sql = "SELECT complete FROM fl_picking_order_detail_table " +
                "WHERE fl_picking_order_detail_id = ? FOR UPDATE";
        List<Integer> list = jdbcTemplate.query(sql, (rs, rn) -> rs.getInt("complete"), detailId);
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

    //更新出库单和来源单状态

    public void updateOutStorageOrderStatusToPicking(Accessories accessories,int after,int before){

        String outSql = "update fl_out_storage_table set complete = ? where fl_out_storage_id = ? and complete = ?";

        String sourceSql = "update fl_source_no_table set complete = ? where fl_source_no_id = ? and complete = ?";

        jdbcTemplate.update(outSql,new Object[]{after,accessories.getMainId(),before});

        jdbcTemplate.update(sourceSql,new Object[]{after,accessories.getFatherId(),before});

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

    public void updatePickingStatus(List<Accessories> accessoriesList){

        String sql = "update fl_picking_order_table set is_collect = 2 where fl_picking_order_id = ? and is_collect = 1";
        List<Object[]> params = new ArrayList<>();

        for (Accessories accessories : accessoriesList) {
            params.add(new Object[]{accessories.getId()});
        }

        jdbcTemplate.batchUpdate(sql,params);

    }

    public Map<String,Object> getDeliveryOrderList(OriginOrder originOrder,int offset){
        StringBuffer sql = new StringBuffer("select * from fl_ship_order_view where complete = 1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from fl_ship_order_view where complete = 1 ");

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

        sql.append(" order by create_time desc limit ?,?");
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

        String sql = "update fl_ship_order_table set storage_code = ? , complete = 2 where fl_ship_order_id = ?";

        return jdbcTemplate.update(sql,new Object[]{accessories.getStorageCode(),accessories.getId()});

    }

    //验证发货单

    public int verifyShipOrder(OriginOrder originOrder){

        String sql = "select count(*) from fl_ship_order_table where ship_code = ? and complete = 2";

        return jdbcTemplate.queryForObject(sql,new Object[]{originOrder.getShipCode()},Integer.class);

    }

    public void delivery(OriginOrder originOrder){

        String sql = "update fl_ship_order_table set complete = 3 , image_url = ? , logistics_code = ? , end_time = ? where ship_code = ? and complete = 2";

        jdbcTemplate.update(sql,new Object[]{originOrder.getImageUrl(),originOrder.getLogisticsCode(),originOrder.getEndTime(),originOrder.getShipCode()});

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

    public String getFlCode(Accessories accessories) {
        String sql = "SELECT fl_code FROM fl_detail_table WHERE fl_name = ? AND fl_type = ? AND fl_color = ? and complete = 1";
        List<String> resultList = jdbcTemplate.query(
                sql,
                new Object[]{accessories.getFlName(), accessories.getFlType(), accessories.getFlColor()},
                (rs, rowNum) -> rs.getString("fl_code")
        );
        return resultList.isEmpty() ? null : resultList.get(0);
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
        String sql = "UPDATE fl_inventory_table SET storage_number = ? where fl_code = ? and storage_code = ?" +
                " and ? >= occupy_number";
        return jdbcTemplate.update(sql, accessories.getRealNumber(),accessories.getFlCode(),accessories.getStorageCode(),accessories.getRealNumber());
    }
    public int completeCheckTask(Accessories accessories){
        String sql = "UPDATE fl_stocktaking_table SET complete = 2 , end_time = ? ,realNumber = ?,remark = ?WHERE fl_stocktaking_id = ?";
        return jdbcTemplate.update(sql, accessories.getEndTime(),accessories.getRealNumber(),accessories.getRemark(),accessories.getId());
    }

    public int updateUserStatus(Accessories accessories){
        String sql = "UPDATE user_table SET user_status = 0 WHERE user_id = ?";
        return jdbcTemplate.update(sql, accessories.getId());
    }


}

