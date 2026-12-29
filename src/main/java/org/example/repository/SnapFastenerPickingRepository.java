package org.example.repository;

import org.example.model.Accessories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class SnapFastenerPickingRepository {
    private final JdbcTemplate jdbc;

    public SnapFastenerPickingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static class PickingRow extends Accessories {
        public Integer outboundDetailId;
    }

    public static class ReturnItem {
        public final long id;
        public final String flCode, flName, storageCode;
        public final BigDecimal quantity;

        public ReturnItem(long id, String flCode, String flName, String storageCode, BigDecimal quantity) {
            this.id = id;
            this.flCode = flCode;
            this.flName = flName;
            this.storageCode = storageCode;
            this.quantity = quantity;
        }
    }

    public void insertPickingDetails(long pickingId, int outboundDetailId, List<Accessories> locations) {
        String sql = "INSERT INTO fl_picking_order_detail_table(fl_picking_order_id,fl_out_storage_detail_id,fl_code,storage_code,stock_number,complete) " +
                "VALUES (?,?,?,?,?,0)";
        for (Accessories location : locations) {
            jdbc.update(sql, pickingId, outboundDetailId, location.getFlCode(), location.getStorageCode(), location.getStorageNumber());
        }
    }

    public boolean lockWorkingOrder(Integer pickingId) {
        return !jdbc.queryForList("SELECT fl_picking_order_id FROM fl_picking_order_table " +
                        "WHERE fl_picking_order_id=? AND complete IN (2,3) FOR UPDATE", Integer.class, pickingId).isEmpty();
    }

    public List<PickingRow> lockPickingRows(int pickingId) {
        return jdbc.query("SELECT d.fl_picking_order_detail_id,d.fl_out_storage_detail_id,d.fl_code,d.storage_code," +
                        "d.stock_number,d.real_number,d.complete,m.fl_name,m.fl_color,m.fl_type " +
                        "FROM fl_picking_order_detail_table d LEFT JOIN fl_detail_table m ON m.fl_code=d.fl_code " +
                        "WHERE d.fl_picking_order_id=? ORDER BY d.fl_picking_order_detail_id FOR UPDATE", (rs, i) -> {
                    PickingRow row = new PickingRow();
                    row.setId(rs.getInt("fl_picking_order_detail_id"));
                    row.outboundDetailId = (Integer) rs.getObject("fl_out_storage_detail_id");
                    row.setFlCode(rs.getString("fl_code"));
                    row.setStorageCode(rs.getString("storage_code"));
                    row.setStockNumber(rs.getBigDecimal("stock_number"));
                    row.setRealNumber(rs.getBigDecimal("real_number"));
                    row.setComplete(rs.getInt("complete"));
                    row.setFlName(rs.getString("fl_name"));
                    row.setFlColor(rs.getString("fl_color"));
                    row.setFlType(rs.getString("fl_type"));
                    return row;
                }, pickingId);
    }

    public void resizePickingRow(int detailId, BigDecimal planned, BigDecimal actual, boolean complete) {
        jdbc.update("UPDATE fl_picking_order_detail_table SET stock_number=?,real_number=?,complete=? WHERE fl_picking_order_detail_id=?",
                planned, actual, complete ? 1 : 0, detailId);
    }

    public void releaseReservation(String code, String location, BigDecimal quantity) {
        int updated = jdbc.update("UPDATE fl_inventory_table SET occupy_number=occupy_number-?,version=version+1 " +
                        "WHERE fl_code=? AND storage_code=? AND complete=1 AND occupy_number>=?",
                quantity, code, location, quantity);
        if (updated != 1) throw new IllegalStateException("无法释放辅料 " + code + " 在库位 " + location + " 的占用，请核对库存");
    }

    public void lockOutbound(int outId) {
        if (jdbc.queryForList("SELECT fl_out_storage_id FROM fl_out_storage_table WHERE fl_out_storage_id=? AND complete BETWEEN 1 AND 5 FOR UPDATE",
                Integer.class, outId).isEmpty()) throw new IllegalStateException("出库单已关闭或不存在，请刷新后重试");
    }

    public List<Accessories> lockLegacyOutboundRows(int outId, String code) {
        String sql = "SELECT o.fl_out_storage_detail_id,o.stock_number FROM fl_out_storage_detail_table o " +
                "WHERE o.fl_out_storage_id=? AND o.fl_code=? AND o.is_assign=1 AND o.stock_number>0 " +
                "AND NOT EXISTS (SELECT 1 FROM fl_picking_order_detail_table d JOIN fl_picking_order_table p ON p.fl_picking_order_id=d.fl_picking_order_id " +
                "WHERE d.fl_out_storage_detail_id=o.fl_out_storage_detail_id AND p.complete>0) " +
                "ORDER BY o.fl_out_storage_detail_id FOR UPDATE";
        return jdbc.query(sql, (rs, i) -> {
            Accessories row = new Accessories();
            row.setId(rs.getInt("fl_out_storage_detail_id"));
            row.setStockNumber(rs.getBigDecimal("stock_number"));
            return row;
        }, outId, code);
    }

    public void reduceAssignedOutbound(int outId, int detailId, String code, BigDecimal quantity) {
        int updated = jdbc.update("UPDATE fl_out_storage_detail_table SET stock_number=stock_number-? " +
                        "WHERE fl_out_storage_detail_id=? AND fl_out_storage_id=? AND fl_code=? AND is_assign=1 AND stock_number>=?",
                quantity, detailId, outId, code, quantity);
        if (updated != 1) throw new IllegalStateException("辅料 " + code + " 的已分配出库数量已变更，请刷新后重试");
    }

    public void addPendingOutbound(int outId, String code, BigDecimal quantity) {
        int updated = jdbc.update("UPDATE fl_out_storage_detail_table SET stock_number=stock_number+? " +
                        "WHERE fl_out_storage_id=? AND fl_code=? AND is_assign=0 ORDER BY fl_out_storage_detail_id LIMIT 1",
                quantity, outId, code);
        if (updated == 0) {
            jdbc.update("INSERT INTO fl_out_storage_detail_table(fl_out_storage_id,fl_code,stock_number,is_assign) VALUES (?,?,?,0)",
                    outId, code, quantity);
        }
    }

    public void addReturn(int pickingId, PickingRow row, BigDecimal quantity) {
        jdbc.update("INSERT INTO fl_picking_kit_return_table(fl_picking_order_id,fl_picking_order_detail_id,fl_code,fl_name,storage_code,quantity) " +
                        "VALUES (?,?,?,?,?,?)", pickingId, row.getId(), row.getFlCode(), row.getFlName(), row.getStorageCode(), quantity);
    }

    public List<ReturnItem> pendingReturns(int pickingId, boolean lock) {
        String sql = "SELECT id,fl_code,fl_name,storage_code,quantity FROM fl_picking_kit_return_table " +
                "WHERE fl_picking_order_id=? AND confirmed_at IS NULL ORDER BY id" + (lock ? " FOR UPDATE" : "");
        return jdbc.query(sql, (rs, i) -> new ReturnItem(rs.getLong("id"), rs.getString("fl_code"), rs.getString("fl_name"),
                rs.getString("storage_code"), rs.getBigDecimal("quantity")), pickingId);
    }

    public boolean hasPendingReturnsForSource(int sourceId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM fl_picking_kit_return_table r JOIN fl_picking_order_table p " +
                "ON p.fl_picking_order_id=r.fl_picking_order_id WHERE p.fl_source_no_id=? AND r.confirmed_at IS NULL", Integer.class, sourceId);
        return count != null && count > 0;
    }

    public void confirmReturn(ReturnItem item, String operator) {
        int updated = jdbc.update("UPDATE fl_inventory_table SET storage_number=storage_number+?,version=version+1 " +
                        "WHERE fl_code=? AND storage_code=? AND complete=1", item.quantity, item.flCode, item.storageCode);
        if (updated != 1) throw new IllegalStateException("辅料 " + item.flCode + " 的原库位 " + item.storageCode + " 库存记录异常，请核对后重试");
        int flow = jdbc.update("INSERT INTO fl_inventory_flow_table(fl_storage_id,storage_code,fl_code,storage_number,create_time,create_operator,complete,transaction_type) " +
                        "SELECT fl_storage_id,storage_code,?,?,NOW(),?,1,'PHYSICAL' FROM fl_storage_table WHERE storage_code=? AND complete=1",
                item.flCode, item.quantity, operator, item.storageCode);
        if (flow != 1) throw new IllegalStateException("原库位 " + item.storageCode + " 未启用，无法确认归还");
        if (jdbc.update("UPDATE fl_picking_kit_return_table SET confirmed_at=NOW(),confirmed_by=? WHERE id=? AND confirmed_at IS NULL",
                operator, item.id) != 1) throw new IllegalStateException("归还记录已变更，请刷新后重试");
    }
}
