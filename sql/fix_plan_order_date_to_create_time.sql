-- 一次性修正：生产单「时效开始时间」plan_order_date 统一改为创建时间 create_time
-- 背景：此前 plan_order_date 多按单号日期推算，导致时效虚高（例：FX260417-0063 单号为 4-17、实际 10-16 建单）
-- 影响行数：1308 行中约 1271 行（37 行已一致）；两列均为 datetime 类型
-- 执行前请先跑【第 1 步】备份，全部语句幂等，可重复执行

-- ================= 1) 备份（只备相关列，便于回滚）=================
CREATE TABLE IF NOT EXISTS fl_source_no_table_bak_plan_date_20261016 AS
SELECT fl_source_no_id, source_no, plan_order_date, create_time, complete
FROM fl_source_no_table;

-- ================= 2) 更新（带主键条件，避免 safe-update 拦截）=================
UPDATE fl_source_no_table
SET plan_order_date = create_time
WHERE fl_source_no_id > 0
  AND create_time IS NOT NULL
  AND (plan_order_date IS NULL OR plan_order_date <> create_time);

-- ================= 3) 校验 =================
-- 3.1 应当只剩 0 行不一致
SELECT COUNT(*) AS 仍不一致行数
FROM fl_source_no_table
WHERE create_time IS NOT NULL
  AND plan_order_date <> create_time;

-- 3.2 抽样看效果
SELECT fl_source_no_id, source_no, plan_order_date, create_time,
       TIMESTAMPDIFF(DAY, plan_order_date, NOW()) AS 时效开始距今天数
FROM fl_source_no_table
ORDER BY fl_source_no_id DESC
LIMIT 10;

-- ================= 回滚（如需）=================
-- UPDATE fl_source_no_table t
--   JOIN fl_source_no_table_bak_plan_date_20261016 b ON b.fl_source_no_id = t.fl_source_no_id
--   SET t.plan_order_date = b.plan_order_date;
