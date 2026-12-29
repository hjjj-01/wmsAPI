-- 辅料生产单发货时间：首次部分发货时间 + 最终完全发货时间。
-- 每次发货的完整时间明细仍保存在 fl_ship_order_table.end_time。
-- 执行前仅备份 fl_source_no_table；脚本可重复执行。

SET @has_partial_shipping_time := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'fl_source_no_table'
      AND column_name = 'partial_shipping_time'
);
SET @add_partial_shipping_time_sql := IF(
    @has_partial_shipping_time = 0,
    'ALTER TABLE fl_source_no_table ADD COLUMN partial_shipping_time DATETIME NULL COMMENT ''First partial shipping time'' AFTER plan_order_date',
    'SELECT ''fl_source_no_table.partial_shipping_time already exists'''
);
PREPARE add_partial_shipping_time_stmt FROM @add_partial_shipping_time_sql;
EXECUTE add_partial_shipping_time_stmt;
DEALLOCATE PREPARE add_partial_shipping_time_stmt;

SET @has_complete_shipping_time := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'fl_source_no_table'
      AND column_name = 'complete_shipping_time'
);
SET @add_complete_shipping_time_sql := IF(
    @has_complete_shipping_time = 0,
    'ALTER TABLE fl_source_no_table ADD COLUMN complete_shipping_time DATETIME NULL COMMENT ''Final complete shipping time'' AFTER partial_shipping_time',
    'SELECT ''fl_source_no_table.complete_shipping_time already exists'''
);
PREPARE add_complete_shipping_time_stmt FROM @add_complete_shipping_time_sql;
EXECUTE add_complete_shipping_time_stmt;
DEALLOCATE PREPARE add_complete_shipping_time_stmt;

-- 未完成订单：首次真实发货时间即部分发货时间。
UPDATE fl_source_no_table src
JOIN (
    SELECT fl_source_no_id, MIN(end_time) AS first_shipping_time
    FROM fl_ship_order_table
    WHERE complete = 3 AND end_time IS NOT NULL
    GROUP BY fl_source_no_id
) shipped ON shipped.fl_source_no_id = src.fl_source_no_id
SET src.partial_shipping_time = COALESCE(src.partial_shipping_time, shipped.first_shipping_time)
WHERE src.complete = 5;

-- 已完成订单：只有存在先后不同的多次发货时间，才可确认曾经部分发货。
UPDATE fl_source_no_table src
JOIN (
    SELECT fl_source_no_id,
           MIN(end_time) AS first_shipping_time,
           MAX(end_time) AS final_shipping_time
    FROM fl_ship_order_table
    WHERE complete = 3 AND end_time IS NOT NULL
    GROUP BY fl_source_no_id
) shipped ON shipped.fl_source_no_id = src.fl_source_no_id
SET src.partial_shipping_time = COALESCE(src.partial_shipping_time, shipped.first_shipping_time)
WHERE src.complete = 6
  AND shipped.first_shipping_time < shipped.final_shipping_time;

-- 完全发货时间取该生产单最后一张已发发货单的结束时间。
UPDATE fl_source_no_table src
JOIN (
    SELECT fl_source_no_id, MAX(end_time) AS final_shipping_time
    FROM fl_ship_order_table
    WHERE complete = 3 AND end_time IS NOT NULL
    GROUP BY fl_source_no_id
) shipped ON shipped.fl_source_no_id = src.fl_source_no_id
SET src.complete_shipping_time = COALESCE(src.complete_shipping_time, shipped.final_shipping_time)
WHERE src.complete = 6;

-- 移除已取消使用的发货时效字段。
SET @has_shipping_aging_days := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'fl_source_no_table'
      AND column_name = 'shipping_aging_days'
);
SET @drop_shipping_aging_days_sql := IF(
    @has_shipping_aging_days = 1,
    'ALTER TABLE fl_source_no_table DROP COLUMN shipping_aging_days',
    'SELECT ''fl_source_no_table.shipping_aging_days already removed'''
);
PREPARE drop_shipping_aging_days_stmt FROM @drop_shipping_aging_days_sql;
EXECUTE drop_shipping_aging_days_stmt;
DEALLOCATE PREPARE drop_shipping_aging_days_stmt;

SELECT COUNT(*) AS source_order_count,
       SUM(partial_shipping_time IS NOT NULL) AS with_partial_shipping_time,
       SUM(complete_shipping_time IS NOT NULL) AS with_complete_shipping_time
FROM fl_source_no_table;
