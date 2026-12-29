-- FL 生产单意外情况字段（可重复执行）
SET NAMES utf8mb4;
USE wms_tools_db;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE()
     AND table_name = 'fl_source_no_table'
     AND column_name = 'unexpected_situation') = 0,
  'ALTER TABLE fl_source_no_table ADD COLUMN unexpected_situation VARCHAR(255) NULL COMMENT ''意外情况'' AFTER remark',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'fl source unexpected situation ready' AS stage;
