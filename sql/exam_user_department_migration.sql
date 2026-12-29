-- ============================================
-- 考试系统：账号（exam_user）新增「部门」字段
-- 数据库: wms_tools_db
-- 执行一次即可（重复执行会报字段已存在，属正常）
-- 说明：
--   考生带部门后，考生端只看到「本部门」以及「部门为空（历史通用卷）」的已发布考试；
--   部门为空 = 不限部门，能看到全部考试（用于平滑过渡，不会把老账号锁死）。
-- ============================================

ALTER TABLE exam_user
  ADD COLUMN department VARCHAR(50) DEFAULT NULL COMMENT '部门：质检/打包/压包（考生按部门查看考试）' AFTER identity,
  ADD INDEX idx_user_department (department);
