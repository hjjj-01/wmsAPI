-- ============================================================
-- 生产单头新增「排单时间」 schedule_time
-- ------------------------------------------------------------
-- 背景（2026-10-16 需求）：
--   1) OMS 排单消息到达即自动建单 → 写入 schedule_time（排单时间）
--   2) 合同签订消息到达后自动回填 plan_order_date（合同签订时间）
--   3) 时效开始时间统一口径 = COALESCE(plan_order_date, schedule_time, create_time)
--      —— 有合同签订时间按它，没有按排单时间，都没有（手工单）按创建时间
--
-- 状态：**线上已确认该列存在（2026-10-16 核查），本文件无需再执行**。
--       后端启动时 AccessoriesRepository.ensureSourceNoColumns() 也会自动补列。
--       保留此文件用于新环境初始化。
--
-- 执行说明：直接执行下面一条 ALTER；若报 1060 (Duplicate column name) 说明已存在，忽略即可。
-- ============================================================

ALTER TABLE fl_source_no_table
  ADD COLUMN schedule_time datetime NULL COMMENT '排单时间（OMS排单消息时间）';


-- ============================================================
-- 校验（可选，单独执行）：应返回 1
-- ============================================================
SELECT COUNT(*) AS has_schedule_time FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'fl_source_no_table'
  AND column_name = 'schedule_time';


-- ============================================================
-- 查看时效字段分布（可选）
-- 有合同签订时间的按它算时效；只有排单时间的按排单时间；都没有的（手工单）按创建时间
-- ============================================================
SELECT COUNT(*) AS total,
       SUM(plan_order_date IS NOT NULL) AS 有合同签订时间,
       SUM(schedule_time IS NOT NULL)   AS 有排单时间,
       SUM(plan_order_date IS NULL AND schedule_time IS NULL) AS 都没有_按创建时间
FROM fl_source_no_table WHERE complete > 0;
