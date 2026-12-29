-- Lasenyun OMS 站内信生产单待办。只新增 fl_ 前缀对象，不触碰其他项目表。
CREATE TABLE IF NOT EXISTS fl_lasenyun_oms_todo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    source_message_id VARCHAR(64) NOT NULL,
    source_template_code VARCHAR(80) NOT NULL,
    source_create_time DATETIME(3) NULL,
    source_content TEXT NULL,
    supplier_no VARCHAR(80) NULL,
    supplier_name VARCHAR(120) NULL,
    production_order_no VARCHAR(80) NULL,
    spu_name VARCHAR(200) NULL,
    quantity DECIMAL(18, 4) NULL,
    fabric_audit_status VARCHAR(40) NULL,
    accessory_audit_status VARCHAR(40) NULL,
    todo_status VARCHAR(20) NOT NULL DEFAULT 'WAIT_AUDIT',
    sync_error VARCHAR(500) NULL,
    is_read TINYINT NOT NULL DEFAULT 0,
    read_by VARCHAR(80) NULL,
    read_time DATETIME(3) NULL,
    built_by VARCHAR(80) NULL,
    built_time DATETIME(3) NULL,
    build_error VARCHAR(500) NULL,
    target_source_order_id BIGINT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_fl_lasenyun_todo_message (source_message_id),
    KEY idx_fl_lasenyun_todo_status (todo_status),
    KEY idx_fl_lasenyun_todo_read (is_read),
    KEY idx_fl_lasenyun_todo_source_time (source_create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 已存在的环境也可重复执行本段；只新增本次 OMS 待办所需字段。
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'fl_lasenyun_oms_todo' AND column_name = 'build_error'),
    'SELECT 1', 'ALTER TABLE fl_lasenyun_oms_todo ADD COLUMN build_error VARCHAR(500) NULL AFTER built_time'));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = (SELECT IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'fl_lasenyun_oms_todo' AND column_name = 'target_source_order_id'),
    'SELECT 1', 'ALTER TABLE fl_lasenyun_oms_todo ADD COLUMN target_source_order_id BIGINT NULL AFTER build_error'));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS fl_lasenyun_oms_sync_state (
    state_key VARCHAR(64) NOT NULL,
    last_create_time DATETIME(3) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (state_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO fl_lasenyun_oms_sync_state (state_key, last_create_time)
VALUES ('notify_message', NULL)
ON DUPLICATE KEY UPDATE state_key = VALUES(state_key);
