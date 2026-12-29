-- 将辅料生产单时效起点从计划下单日期改为合同签订/排单完成时间。
-- 保留原字段名以兼容现有接口，仅将类型改为 DATETIME。
SET @sql = (SELECT IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'fl_source_no_table'
      AND column_name = 'plan_order_date' AND data_type = 'datetime'
), 'SELECT 1',
  'ALTER TABLE fl_source_no_table MODIFY COLUMN plan_order_date DATETIME NULL COMMENT ''时效开始时间（合同签订或排单完成）'''));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE fl_source_no_table
SET plan_order_date = CAST(create_time AS DATETIME)
WHERE plan_order_date IS NULL AND create_time IS NOT NULL;
