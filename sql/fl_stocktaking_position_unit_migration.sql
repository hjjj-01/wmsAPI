-- FL 库位盘点单位字段迁移（可重复执行）
SET NAMES utf8mb4;
USE wms_tools_db;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE()
     AND table_name = 'fl_stocktaking_storage_data_table'
     AND column_name = 'fl_unit') = 0,
  'ALTER TABLE fl_stocktaking_storage_data_table ADD COLUMN fl_unit VARCHAR(10) NULL COMMENT ''盘点单位：个、米、码、斤'' AFTER fl_number',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 历史盘点记录优先使用辅料档案中的单位进行回填。
UPDATE fl_stocktaking_storage_data_table d
JOIN fl_detail_table f ON f.fl_code = d.fl_code
SET d.fl_unit = f.fl_unit
WHERE (d.fl_unit IS NULL OR d.fl_unit = '')
  AND f.fl_unit IS NOT NULL
  AND f.fl_unit <> '';

CREATE OR REPLACE ALGORITHM=UNDEFINED
SQL SECURITY DEFINER
VIEW fl_stocktaking_storage_view AS
SELECT
  s.stocktaking_storage_id,
  s.stocktaking_storage,
  s.user_id,
  s.create_time,
  s.end_time,
  s.is_complete,
  u.nick_name AS picking_operator,
  d.fl_code,
  d.fl_number,
  d.fl_unit,
  f.fl_all_name
FROM fl_stocktaking_storage_table s
LEFT JOIN user_table u
  ON s.user_id = u.user_id
LEFT JOIN fl_stocktaking_storage_data_table d
  ON s.stocktaking_storage = d.stocktaking_storage
LEFT JOIN fl_detail_table f
  ON d.fl_code = f.fl_code;

SELECT 'fl stocktaking position unit ready' AS stage;
