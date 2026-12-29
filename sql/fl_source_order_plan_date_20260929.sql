-- 辅料生产单增加计划下单日期，并从 FXyyMMdd-... 单号回填历史数据。
-- 无法识别的早期 CS/测试单号保留 NULL。

ALTER TABLE fl_source_no_table
    ADD COLUMN plan_order_date DATE NULL COMMENT '计划下单日期，由生产单号FX后的6位日期解析'
    AFTER create_operator;

UPDATE fl_source_no_table
SET plan_order_date = STR_TO_DATE(SUBSTRING(TRIM(source_no), 3, 6), '%y%m%d')
WHERE TRIM(source_no) REGEXP '^FX[0-9]{6}-'
  AND STR_TO_DATE(SUBSTRING(TRIM(source_no), 3, 6), '%y%m%d') IS NOT NULL;

SELECT COUNT(*) AS total_orders,
       SUM(plan_order_date IS NOT NULL) AS parsed_orders,
       SUM(plan_order_date IS NULL) AS unparsed_orders
FROM fl_source_no_table;

SELECT fl_source_no_id, source_no, create_time
FROM fl_source_no_table
WHERE plan_order_date IS NULL
ORDER BY fl_source_no_id;
