-- 辅料供应商与入库批次迁移（可重复执行；只改结构，不写入业务数据）
SET NAMES utf8mb4;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE()
     AND table_name = 'fl_detail_table'
     AND column_name = 'supplier') = 0,
  'ALTER TABLE fl_detail_table ADD COLUMN supplier VARCHAR(255) NULL COMMENT ''供应商'' AFTER fl_color',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 只为启用档案生成唯一键；停用记录和未维护供应商的历史记录不参与唯一约束。
SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE()
     AND table_name = 'fl_detail_table'
     AND column_name = 'active_supplier_key') = 0,
  'ALTER TABLE fl_detail_table ADD COLUMN active_supplier_key CHAR(32) GENERATED ALWAYS AS (CASE WHEN complete = 1 AND supplier IS NOT NULL AND supplier <> '''' THEN MD5(CONCAT(fl_all_name, CHAR(1), TRIM(supplier))) ELSE NULL END) STORED COMMENT ''启用档案的全称+供应商唯一键'' AFTER supplier',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 旧的“全称单独唯一”约束会让同款不同供应商无法共存；迁移时自动移除。
SET @old_unique_index := (
  SELECT index_name FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'fl_detail_table'
    AND column_name = 'fl_all_name'
    AND non_unique = 0
    AND index_name <> 'PRIMARY'
    AND seq_in_index = 1
  ORDER BY index_name
  LIMIT 1
);
SET @sql := IF(
  @old_unique_index IS NULL,
  'SELECT 1',
  CONCAT('ALTER TABLE fl_detail_table DROP INDEX `', @old_unique_index, '`')
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE()
     AND table_name = 'fl_detail_table'
     AND index_name = 'uk_fl_detail_active_supplier') = 0,
  'ALTER TABLE fl_detail_table ADD UNIQUE KEY uk_fl_detail_active_supplier (active_supplier_key)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE()
     AND table_name = 'fl_in_storage_table'
     AND column_name = 'batch') = 0,
  'ALTER TABLE fl_in_storage_table ADD COLUMN batch VARCHAR(255) NULL COMMENT ''入库批次'' AFTER in_storage_code',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'fl supplier and batch ready' AS stage;
