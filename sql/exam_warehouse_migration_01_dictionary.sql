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

-- 阶段 1：仓库字典（可重复执行）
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

INSERT INTO exam_warehouse (code, name, sort_order) VALUES
  ('PD', '普达', 1),
  ('HC', '好春', 2),
  ('YY', '雅艺', 3)
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  enabled = 1,
  sort_order = VALUES(sort_order);

SELECT id, code, name, enabled, sort_order FROM exam_warehouse ORDER BY sort_order, id;
