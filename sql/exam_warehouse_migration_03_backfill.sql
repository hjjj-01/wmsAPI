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
