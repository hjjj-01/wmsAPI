package org.example.repository;

import org.example.model.PudaBagBarcodeRequest;
import org.example.model.PudaBagName;
import org.example.model.PudaBagRecord;
import org.example.model.PudaBagScan;
import org.example.model.PudaBackGoods;
import org.example.model.PudaCompany;
import org.example.model.PudaPdaRecord;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public class PudaRepository {
    private static final String PDA_COLUMNS = "hc_pda_id, pdaNo, operator, remark, dateTime, backTime, action, sark";
    private static final String BAG_COLUMNS = "operator, dateTime, bag2232, bag2832, bag2838, bag3040, "
            + "bag3443, bag3545, bag1823, bag2025, bag2428, bag2828, bag3525, bag3038, bag4564, bag4670, bagBig";
    private final JdbcTemplate jdbcTemplate;

    public PudaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<PudaCompany> checkCompany() {
        String sql = "select company_id, company_name, company_short_en from company_table";
        return jdbcTemplate.query(sql, (rs, rowNum) -> new PudaCompany(
                rs.getString("company_id"), rs.getString("company_name"), rs.getString("company_short_en")));
    }

    public void commitBackGoods(List<PudaBackGoods> records) {
        String createOrderSql = "CALL insert_auto_backorder_code(?,?,?)";
        String insertGoodsSql = "insert into back_orders_sku_table(sku,skuNum,backOrders) values(?,?,?)";
        PudaBackGoods first = records.get(0);
        String backOrders = jdbcTemplate.execute((ConnectionCallback<String>) connection -> {
            try (CallableStatement statement = connection.prepareCall(createOrderSql)) {
                statement.setString(1, first.getCompanyName());
                statement.setString(2, first.getCreateTime());
                statement.registerOutParameter(3, Types.VARCHAR);
                statement.execute();
                return statement.getString(3);
            }
        });
        if (backOrders == null || backOrders.trim().isEmpty()) {
            throw new DataIntegrityViolationException("生成退货单号失败");
        }
        for (PudaBackGoods record : records) {
            if (jdbcTemplate.update(insertGoodsSql, record.getSku(), record.getSkuNum(), backOrders) != 1) {
                throw new DataIntegrityViolationException("退货明细写入失败");
            }
        }
    }

    public List<PudaBackGoods> getBackOrdersList() {
        String sql = "select backOrders, createTime, companyName, complete from backorders_table "
                + "where complete in ('未复核', '已复核')";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            PudaBackGoods record = new PudaBackGoods();
            record.setBackOrders(rs.getString("backOrders"));
            record.setCreateTime(rs.getString("createTime"));
            record.setCompanyName(rs.getString("companyName"));
            record.setComplete(rs.getString("complete"));
            return record;
        });
    }

    public List<PudaBackGoods> getBackOrderDetail(String backOrders) {
        String sql = "select backOrders, sku, skuNum, companyName, companyId, companyShort, companyShortEn "
                + "from back_orders_list_view where backOrders = ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            PudaBackGoods record = new PudaBackGoods();
            record.setBackOrders(rs.getString("backOrders"));
            record.setSku(rs.getString("sku"));
            record.setSkuNum(rs.getLong("skuNum"));
            record.setCompanyName(rs.getString("companyName"));
            record.setCompanyId(rs.getString("companyId"));
            record.setCompanyShort(rs.getString("companyShort"));
            record.setCompanyShortEn(rs.getString("companyShortEn"));
            return record;
        }, backOrders);
    }

    public int verifyBackOrder(String backOrders) {
        String sql = "update backorders_table set complete = '已复核' where backOrders = ?";
        return jdbcTemplate.update(sql, backOrders);
    }

    public List<PudaPdaRecord> findPda(String pdaNo) {
        return jdbcTemplate.query("select " + PDA_COLUMNS + " from pd_pda_table where pdaNo = ?",
                this::mapPda, pdaNo);
    }

    public int borrowPda(PudaPdaRecord record, Integer id) {
        String sql = "update pd_pda_table set operator = ?, action = '已取走', dateTime = ?, "
                + "remark = null, backTime = null where hc_pda_id = ? and action = '空闲中' and sark = ?";
        return jdbcTemplate.update(sql, record.getOperator(), record.getDateTime(), id, record.getSark());
    }

    public int returnPda(PudaPdaRecord record, PudaPdaRecord existing) {
        String sql = "update pd_pda_table set remark = ?, action = '空闲中', backTime = ? "
                + "where hc_pda_id = ? and action <=> ? and sark = ?";
        return jdbcTemplate.update(sql, record.getOperator(), record.getDateTime(),
                existing.getId(), existing.getAction(), record.getSark());
    }

    public int insertPdaOperation(PudaPdaRecord existing, PudaPdaRecord record) {
        String sql = "insert into pd_pda_operation_log (pda_no, operator, action, sark, operation_time) "
                + "values (?, ?, ?, ?, ?)";
        return jdbcTemplate.update(sql, existing.getPdaNo(), record.getOperator(), record.getAction(),
                existing.getSark(), record.getDateTime());
    }

    public List<PudaPdaRecord> pdaCheck(PudaPdaRecord record) {
        String sql = "select " + PDA_COLUMNS + " from pd_pda_table";
        if (record.getAction() != null && !record.getAction().isEmpty()) {
            return jdbcTemplate.query(sql + " where action = ? order by pdaNo", this::mapPda, record.getAction());
        }
        return jdbcTemplate.query(sql + " order by pdaNo", this::mapPda);
    }

    public int bagCommit(PudaBagRecord record) {
        String sql = "insert into pd_bag_table (operator, dateTime, bag2232, bag2832, bag2838, bag3040, "
                + "bag3443, bag3545, bag1823, bag2025, bag2428, bag2828, bag3525, bag3038, bag4564, bag4670, "
                + "bagBig, complete) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)";
        return jdbcTemplate.update(sql, record.getOperator(), record.getDateTime(), record.getBag2232(),
                record.getBag2832(), record.getBag2838(), record.getBag3040(), record.getBag3443(),
                record.getBag3545(), record.getBag1823(), record.getBag2025(), record.getBag2428(),
                record.getBag2828(), record.getBag3525(), record.getBag3038(), record.getBag4564(),
                record.getBag4670(), record.getBagBig());
    }

    public List<PudaBagRecord> bagCheck(PudaBagRecord record) {
        String table;
        if ("普达仓".equals(record.getStock())) {
            table = "pd_bag_table";
        } else if ("雅艺仓".equals(record.getStock())) {
            table = "yy_bag_table";
        } else {
            throw new IllegalArgumentException("仓库未上传");
        }
        StringBuilder sql = new StringBuilder("select pd_bag_id, ").append(BAG_COLUMNS)
                .append(" from ").append(table).append(" where (complete is null or complete <> 0)");
        List<Object> params = new ArrayList<>();
        appendDateRange(record, sql, params);
        sql.append(" order by dateTime desc");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            PudaBagRecord bag = mapBag(rs, rowNum);
            bag.setPdBagId(rs.getInt("pd_bag_id"));
            bag.setStock(record.getStock());
            return bag;
        }, params.toArray());
    }

    public List<PudaBagRecord> newBagCheck(PudaBagRecord record) {
        StringBuilder sql = new StringBuilder("select ").append(BAG_COLUMNS)
                .append(", warehouse from pd_new_bag_view where 1 = 1");
        List<Object> params = new ArrayList<>();
        appendDateRange(record, sql, params);
        if (record.getStock() != null && !record.getStock().isEmpty()) {
            sql.append(" and warehouse = ?");
            params.add(record.getStock());
        }
        sql.append(" order by dateTime desc");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            PudaBagRecord bag = mapBag(rs, rowNum);
            bag.setStock(rs.getString("warehouse"));
            return bag;
        }, params.toArray());
    }

    private void appendDateRange(PudaBagRecord record, StringBuilder sql, List<Object> params) {
        if (record.getDateTime() != null && !record.getDateTime().trim().isEmpty()) {
            sql.append(" and dateTime between ? and ?");
            params.add(record.getDateTime());
            params.add(record.getBackTime());
        }
    }

    public int bagDelete(Integer pdBagId) {
        return jdbcTemplate.update("update pd_bag_table set complete = 0 where pd_bag_id = ? "
                + "and (complete is null or complete <> 0)", pdBagId);
    }

    public List<PudaBagName> bagGetName(String warehouse) {
        String sql = "select person_name, person from pd_bag_user_table where warehouse = ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            PudaBagName person = new PudaBagName();
            person.setPersonName(rs.getString("person_name"));
            person.setPerson(rs.getString("person"));
            return person;
        }, warehouse);
    }

    public boolean hasBagBarcodePerson(String person) {
        String sql = "select exists(select 1 from pd_bag_user_table where BINARY person = BINARY ?)";
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(sql, Boolean.class, person));
    }

    public Long findLastBagBarcodeSequence(String person) {
        String sql = "select max(cast(substring(barcode, char_length(person) + 1) as unsigned)) "
                + "from bag_code_table where BINARY person = BINARY ? "
                + "and BINARY left(barcode, char_length(person)) = BINARY person "
                + "and substring(barcode, char_length(person) + 1) regexp '^[0-9]+$'";
        return jdbcTemplate.queryForObject(sql, Long.class, person);
    }

    public void insertBagBarcodes(PudaBagBarcodeRequest request, long firstSequence, int printNums) {
        String sql = "insert into bag_code_table (barcode, person, spec, warehouse, complete) values (?, ?, ?, ?, 0)";
        int batchSize = 1000;
        for (int offset = 0; offset < printNums; ) {
            int size = Math.min(batchSize, printNums - offset);
            List<Object[]> rows = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                String barcode = request.getPerson() + String.format(Locale.ROOT, "%05d", firstSequence + offset + i);
                rows.add(new Object[]{barcode, request.getPerson(), request.getSpec(), request.getWarehouse()});
            }
            int[] affectedRows = jdbcTemplate.batchUpdate(sql, rows);
            if (affectedRows.length != size) {
                throw new DataIntegrityViolationException("Incomplete bag barcode batch");
            }
            for (int count : affectedRows) {
                if (count != 1 && count != Statement.SUCCESS_NO_INFO) {
                    throw new DataIntegrityViolationException("Unexpected bag barcode insert result");
                }
            }
            offset += size;
        }
    }

    public List<PudaBagScan> findBagCode(String barcode) {
        return jdbcTemplate.query("select bag_code_id, barcode, complete from bag_code_table where barcode = ?",
                (rs, rowNum) -> {
                    PudaBagScan scan = new PudaBagScan();
                    scan.setId(rs.getInt("bag_code_id"));
                    scan.setBarcode(rs.getString("barcode"));
                    scan.setComplete((Integer) rs.getObject("complete"));
                    return scan;
                }, barcode);
    }

    public int updateBagCode(PudaBagScan scan, Integer id) {
        return jdbcTemplate.update("update bag_code_table set complete = 1, complete_time = ? "
                + "where bag_code_id = ? and complete = 0", scan.getDateTime(), id);
    }

    private PudaPdaRecord mapPda(ResultSet rs, int rowNum) throws SQLException {
        PudaPdaRecord record = new PudaPdaRecord();
        record.setId(rs.getInt("hc_pda_id"));
        record.setOperator(rs.getString("operator"));
        record.setRemark(rs.getString("remark"));
        record.setPdaNo(rs.getString("pdaNo"));
        record.setAction(rs.getString("action"));
        record.setDateTime(rs.getString("dateTime"));
        record.setBackTime(rs.getString("backTime"));
        record.setSark(rs.getString("sark"));
        return record;
    }

    private PudaBagRecord mapBag(ResultSet rs, int rowNum) throws SQLException {
        PudaBagRecord record = new PudaBagRecord();
        record.setOperator(rs.getString("operator"));
        record.setDateTime(rs.getString("dateTime"));
        record.setBag2232(rs.getLong("bag2232"));
        record.setBag2832(rs.getLong("bag2832"));
        record.setBag2838(rs.getLong("bag2838"));
        record.setBag3040(rs.getLong("bag3040"));
        record.setBag3443(rs.getLong("bag3443"));
        record.setBag3545(rs.getLong("bag3545"));
        record.setBag1823(rs.getLong("bag1823"));
        record.setBag2025(rs.getLong("bag2025"));
        record.setBag2428(rs.getLong("bag2428"));
        record.setBag2828(rs.getLong("bag2828"));
        record.setBag3525(rs.getLong("bag3525"));
        record.setBag3038(rs.getLong("bag3038"));
        record.setBag4564(rs.getLong("bag4564"));
        record.setBag4670(rs.getLong("bag4670"));
        record.setBagBig(rs.getLong("bagBig"));
        return record;
    }
}
