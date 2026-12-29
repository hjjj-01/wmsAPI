-- ============================================================
-- 出库单列表视图补列：排单时间 + 中台出库状态
-- ------------------------------------------------------------
-- 背景：视图在创建时固化了列，源表 fl_source_no_table 加列后不会自动带上，
--       缺列会导致出库单列表直接报 Unknown column。
--       需要的列：schedule_time（排单时间）、source_create_time、
--                 oms_out_status / oms_out_time（中台出库状态）
--
-- 执行说明：
--   1) 下面这条 CREATE OR REPLACE VIEW 就是全部改动，单独选中执行即可；
--   2) 幂等，可重复执行；
--   3) 后端启动时也会自动检测并重建（AccessoriesRepository.ensureOutStorageViewColumns），
--      所以**不执行也不会报错**，本文件供需要手工处理时使用。
-- ============================================================

CREATE OR REPLACE VIEW fl_out_storage_view AS
SELECT
  o.fl_out_storage_id AS fl_out_storage_id,
  o.out_storage_code AS out_storage_code,
  o.fl_source_no_id AS fl_source_no_id,
  s.source_no AS source_no,
  o.complete AS complete,
  o.create_time AS create_time,
  o.create_operator AS create_operator,
  s.plan_order_date AS plan_order_date,
  s.schedule_time AS schedule_time,
  s.create_time AS source_create_time,
  s.oms_out_status AS oms_out_status,
  s.oms_out_time AS oms_out_time,
  s.target_style AS target_style,
  s.count AS count
FROM fl_out_storage_table o
JOIN fl_source_no_table s ON s.fl_source_no_id = o.fl_source_no_id;


-- ============================================================
-- 校验（可选，单独执行）：应返回 4 行
-- ============================================================
SELECT column_name, column_type
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'fl_out_storage_view'
  AND column_name IN ('schedule_time', 'source_create_time', 'oms_out_status', 'oms_out_time');
