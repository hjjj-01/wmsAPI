-- 辅料生产单增加加急标记，0=普通，1=加急。
SET @urgent_column_exists := (
  SELECT COUNT(*)
    FROM information_schema.columns
   WHERE table_schema = DATABASE()
     AND table_name = 'fl_source_no_table'
     AND column_name = 'is_urgent'
);

SET @urgent_ddl := IF(
  @urgent_column_exists = 0,
  'ALTER TABLE fl_source_no_table ADD COLUMN is_urgent TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''是否加急：0否，1是'' AFTER unexpected_situation',
  'SELECT ''fl_source_no_table.is_urgent already exists'''
);

PREPARE urgent_stmt FROM @urgent_ddl;
EXECUTE urgent_stmt;
DEALLOCATE PREPARE urgent_stmt;

