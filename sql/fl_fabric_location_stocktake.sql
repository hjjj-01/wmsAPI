-- 面料库位盘点：仅新增独立业务表，不改动历史面料库存。
-- 在部署新后端之前执行；InnoDB 用于整单提交、并发校验及失败回滚。
CREATE TABLE IF NOT EXISTS fl_fabric_stocktake_location (
 box_code VARCHAR(100) NOT NULL PRIMARY KEY,
 imported_by VARCHAR(200) NOT NULL,
 imported_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fl_fabric_stocktake_task (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 box_code VARCHAR(100) NOT NULL,
 active_box VARCHAR(100) NULL COMMENT '同一跺脚架仅允许一个未结束任务',
 user_id INT NOT NULL,
 assignee VARCHAR(100) NOT NULL,
 creator VARCHAR(200) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'assigned',
 revision INT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 start_time DATETIME NULL,
 end_time DATETIME NULL,
 finished_by VARCHAR(200) NULL,
 UNIQUE KEY uk_fabric_stocktake_active_box (active_box),
 KEY idx_fabric_stocktake_box (box_code, id),
 KEY idx_fabric_stocktake_user (user_id, status, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 兼容此前已使用过派单功能的库位；不修改既有盘点记录。
INSERT IGNORE INTO fl_fabric_stocktake_location(box_code,imported_by,imported_at)
SELECT box_code,MIN(creator),MIN(create_time) FROM fl_fabric_stocktake_task GROUP BY box_code;

CREATE TABLE IF NOT EXISTS fl_fabric_stocktake_item (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 task_id BIGINT NOT NULL,
 fabric_code VARCHAR(100) NOT NULL,
 fabric_name VARCHAR(255) NULL,
 fabric_color VARCHAR(255) NULL,
 fabric_spec VARCHAR(255) NULL,
 expected TINYINT NOT NULL DEFAULT 0,
 scanned TINYINT NOT NULL DEFAULT 0,
 is_extra TINYINT NOT NULL DEFAULT 0,
 known_code TINYINT NOT NULL DEFAULT 0,
 missing_confirmed TINYINT NOT NULL DEFAULT 0,
 initial_state LONGTEXT NOT NULL,
 baseline_state LONGTEXT NOT NULL,
 original_box VARCHAR(1000) NULL,
 current_box VARCHAR(1000) NULL,
 original_weight DECIMAL(20,6) NULL,
 baseline_weight DECIMAL(20,6) NULL,
 measured_weight DECIMAL(20,6) NULL,
 difference_weight DECIMAL(20,6) NULL,
 conflict_note VARCHAR(500) NULL,
 scan_time DATETIME NULL,
 scan_by VARCHAR(200) NULL,
 weigh_time DATETIME NULL,
 weigh_by VARCHAR(200) NULL,
 applied_time DATETIME NULL,
 auto_location_action VARCHAR(20) NULL,
 auto_location_from VARCHAR(255) NULL,
 auto_location_to VARCHAR(255) NULL,
 auto_location_time DATETIME NULL,
 auto_location_note VARCHAR(500) NULL,
 UNIQUE KEY uk_fabric_stocktake_item (task_id, fabric_code),
 CONSTRAINT fk_fabric_stocktake_task FOREIGN KEY (task_id) REFERENCES fl_fabric_stocktake_task(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
