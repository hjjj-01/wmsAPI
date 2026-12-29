-- 先执行本脚本，再更新 WMS 后端。保留已有拣货明细，旧记录的关联字段为空。
SET @link_exists := (SELECT COUNT(*) FROM information_schema.columns
 WHERE table_schema=DATABASE() AND table_name='fl_picking_order_detail_table'
 AND column_name='fl_out_storage_detail_id');
SET @link_ddl := IF(@link_exists=0,
 'ALTER TABLE fl_picking_order_detail_table ADD COLUMN fl_out_storage_detail_id INT NULL, ADD INDEX idx_fl_picking_detail_out_line (fl_out_storage_detail_id)',
 'SELECT 1');
PREPARE stmt FROM @link_ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS fl_picking_kit_return_table (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    fl_picking_order_id INT NOT NULL,
    fl_picking_order_detail_id INT NOT NULL,
    fl_code VARCHAR(100) NOT NULL,
    fl_name VARCHAR(255) NOT NULL,
    storage_code VARCHAR(100) NOT NULL,
    quantity DECIMAL(20,6) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    confirmed_at DATETIME NULL,
    confirmed_by VARCHAR(200) NULL,
    KEY idx_fl_picking_kit_return_pending (fl_picking_order_id, confirmed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
