-- ============================================
-- 考试系统：题库 / 试卷新增「部门」字段
-- 数据库: wms_tools_db
-- 执行一次即可（重复执行会报字段已存在，属正常）
-- ============================================

-- 1. 题库表新增部门字段（质检 / 打包 / 压包）
ALTER TABLE exam_question
  ADD COLUMN department VARCHAR(50) DEFAULT NULL COMMENT '部门：质检/打包/压包' AFTER category,
  ADD INDEX idx_department (department);

-- 历史题目默认归到「质检」
UPDATE exam_question SET department = '质检' WHERE department IS NULL OR department = '';

-- 2. 考试表新增部门字段（记录本次考试是从哪个部门的题库组卷）
ALTER TABLE exam_paper
  ADD COLUMN department VARCHAR(50) DEFAULT NULL COMMENT '部门：质检/打包/压包' AFTER warehouse_id;
