-- 考试系统仓库维度迁移（一次性脚本，幂等）
-- 如果客户端仍因 4031 中断，可在新连接中依次执行：
--   exam_warehouse_migration_01_dictionary.sql
--   exam_warehouse_migration_02_columns.sql
--   exam_warehouse_migration_03_backfill.sql
-- 三个阶段均可重复执行；不要在同一连接空等，阶段 2/3 完成后会输出校验结果。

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

-- 阶段 1：仓库字典
CREATE TABLE IF NOT EXISTS exam_warehouse (
  id INT PRIMARY KEY AUTO_INCREMENT COMMENT '仓库ID',
  code VARCHAR(32) NOT NULL COMMENT '仓库编码：PD/HC/YY',
  name VARCHAR(100) NOT NULL COMMENT '仓库名称',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用 0否 1是',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_exam_warehouse_code (code),
  UNIQUE KEY uk_exam_warehouse_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试仓库字典';
INSERT INTO exam_warehouse (code, name, sort_order) VALUES ('PD', '普达', 1), ('HC', '好春', 2), ('YY', '雅艺', 3) ON DUPLICATE KEY UPDATE name=VALUES(name), enabled=1, sort_order=VALUES(sort_order);

-- 阶段 2：业务表列和索引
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

-- 阶段 3：历史数据回填
-- 阶段 3：历史数据回填（可重复执行；仅填充 NULL）
-- 先执行阶段 1、2。本阶段可在数据量较大时单独执行。
SET @pd_id := (SELECT id FROM exam_warehouse WHERE code = 'PD' LIMIT 1);
UPDATE exam_paper SET warehouse_id = @pd_id WHERE warehouse_id IS NULL;
UPDATE exam_user SET warehouse_id = @pd_id WHERE warehouse_id IS NULL AND type IN ('student', 'examiner');
UPDATE exam_user SET warehouse_id = NULL WHERE type = 'admin';
UPDATE exam_record r LEFT JOIN exam_paper p ON p.id = r.paper_id SET r.warehouse_id = COALESCE(p.warehouse_id, @pd_id) WHERE r.warehouse_id IS NULL;
UPDATE exam_certificate c LEFT JOIN exam_paper p ON p.id = c.paper_id SET c.warehouse_id = COALESCE(p.warehouse_id, @pd_id) WHERE c.warehouse_id IS NULL;

SELECT 'exam_warehouse' AS table_name, id, code, name, enabled FROM exam_warehouse ORDER BY sort_order, id;
SELECT 'exam_paper' AS table_name, warehouse_id, COUNT(*) AS row_count FROM exam_paper GROUP BY warehouse_id ORDER BY warehouse_id;
SELECT 'exam_user' AS table_name, warehouse_id, type, COUNT(*) AS row_count FROM exam_user GROUP BY warehouse_id, type ORDER BY warehouse_id, type;
SELECT 'exam_record' AS table_name, warehouse_id, COUNT(*) AS row_count FROM exam_record GROUP BY warehouse_id ORDER BY warehouse_id;
SELECT 'exam_certificate' AS table_name, warehouse_id, COUNT(*) AS row_count FROM exam_certificate GROUP BY warehouse_id ORDER BY warehouse_id;
