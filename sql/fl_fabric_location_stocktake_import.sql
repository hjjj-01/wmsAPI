-- 已执行旧版 fl_fabric_location_stocktake.sql 时，只需执行此升级脚本。
-- 新部署直接执行最新版 fl_fabric_location_stocktake.sql。
CREATE TABLE IF NOT EXISTS fl_fabric_stocktake_location (
 box_code VARCHAR(100) NOT NULL PRIMARY KEY,
 imported_by VARCHAR(200) NOT NULL,
 imported_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO fl_fabric_stocktake_location(box_code,imported_by,imported_at)
SELECT box_code,MIN(creator),MIN(create_time) FROM fl_fabric_stocktake_task GROUP BY box_code;

SET @fabric_stocktake_index_sql = IF(
 (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE()
  AND table_name='fl_fabric_stocktake_task' AND index_name='idx_fabric_stocktake_box')=0,
 'ALTER TABLE fl_fabric_stocktake_task ADD INDEX idx_fabric_stocktake_box(box_code,id)',
 'SELECT 1');
PREPARE fabric_stocktake_index_stmt FROM @fabric_stocktake_index_sql;
EXECUTE fabric_stocktake_index_stmt;
DEALLOCATE PREPARE fabric_stocktake_index_stmt;
