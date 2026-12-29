-- 每个阶段都可在新的数据库连接中单独执行。
-- 4031（inactivity disconnect）通常由连接等待/网络空闲超时引起；
-- 下面参数只作用于当前连接，不修改服务器全局配置。
SET SESSION wait_timeout = 28800;
SET SESSION interactive_timeout = 28800;
SET SESSION net_read_timeout = 600;
SET SESSION net_write_timeout = 600;
SET SESSION lock_wait_timeout = 600;
SET NAMES utf8mb4;
USE wms_tools_db;

-- 阶段 2：业务表仓库列和索引（可重复执行）
-- 先执行阶段 1；本阶段不修改数据，执行时间较短。
SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'exam_paper' AND column_name = 'warehouse_id') = 0, 'ALTER TABLE exam_paper ADD COLUMN warehouse_id INT NULL COMMENT ''所属仓库ID'' AFTER id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'exam_user' AND column_name = 'warehouse_id') = 0, 'ALTER TABLE exam_user ADD COLUMN warehouse_id INT NULL COMMENT ''所属仓库ID；管理员为空表示全局'' AFTER id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'exam_record' AND column_name = 'warehouse_id') = 0, 'ALTER TABLE exam_record ADD COLUMN warehouse_id INT NULL COMMENT ''所属仓库ID'' AFTER id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'exam_certificate' AND column_name = 'warehouse_id') = 0, 'ALTER TABLE exam_certificate ADD COLUMN warehouse_id INT NULL COMMENT ''所属仓库ID'' AFTER id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'exam_paper' AND index_name = 'idx_exam_paper_warehouse') = 0, 'ALTER TABLE exam_paper ADD INDEX idx_exam_paper_warehouse (warehouse_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'exam_user' AND index_name = 'idx_exam_user_warehouse') = 0, 'ALTER TABLE exam_user ADD INDEX idx_exam_user_warehouse (warehouse_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'exam_record' AND index_name = 'idx_exam_record_warehouse') = 0, 'ALTER TABLE exam_record ADD INDEX idx_exam_record_warehouse (warehouse_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'exam_certificate' AND index_name = 'idx_exam_certificate_warehouse') = 0, 'ALTER TABLE exam_certificate ADD INDEX idx_exam_certificate_warehouse (warehouse_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SELECT 'columns and indexes ready' AS stage;
