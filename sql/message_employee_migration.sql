-- 消息员工名单与部门扩展。
-- 员工和 user_table 完全独立；员工端第一次连接即自动注册。
-- 请在 message_notification_migration.sql 之后执行。脚本可重复执行。

CREATE TABLE IF NOT EXISTS message_department (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息部门 ID',
    name VARCHAR(100) NOT NULL COMMENT '部门名称',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_message_department_name (name),
    INDEX idx_message_department_status (status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息员工部门';

CREATE TABLE IF NOT EXISTS message_employee (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息员工 ID',
    name VARCHAR(100) NOT NULL COMMENT '员工显示名称',
    department_id BIGINT NOT NULL COMMENT '消息部门 ID',
    server_address VARCHAR(500) NULL COMMENT '员工端注册时上报的服务器地址',
    client_id VARCHAR(128) NOT NULL COMMENT '员工端安装实例 ID',
    token_hash CHAR(64) NOT NULL COMMENT '员工端 opaque token 的 SHA-256 摘要',
    device_name VARCHAR(100) NULL,
    client_version VARCHAR(50) NULL,
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    first_registered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_connected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_ip VARCHAR(64) NULL,
    UNIQUE KEY uk_message_employee_client (client_id),
    UNIQUE KEY uk_message_employee_token (token_hash),
    INDEX idx_message_employee_department (department_id, status),
    INDEX idx_message_employee_status (status, last_connected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息提醒独立员工名单';

-- 旧版本消息表以 user_id 保存收件人/会话。新增 employee_id 后，新逻辑只使用该字段，
-- user_id 同时写入员工 ID 以兼容旧程序。以下动态 DDL 可安全重复执行。
SET @db_name = DATABASE();
SELECT COUNT(*) INTO @recipient_employee_column
  FROM information_schema.columns
 WHERE table_schema=@db_name AND table_name='message_notification_recipient'
   AND column_name='employee_id';
SET @recipient_alter = IF(@recipient_employee_column=0,
    'ALTER TABLE message_notification_recipient ADD COLUMN employee_id BIGINT NULL COMMENT ''独立消息员工 ID'' AFTER user_id',
    'SELECT 1');
PREPARE stmt_recipient FROM @recipient_alter;
EXECUTE stmt_recipient;
DEALLOCATE PREPARE stmt_recipient;

SELECT COUNT(*) INTO @session_employee_column
  FROM information_schema.columns
 WHERE table_schema=@db_name AND table_name='message_client_session'
   AND column_name='employee_id';
SET @session_alter = IF(@session_employee_column=0,
    'ALTER TABLE message_client_session ADD COLUMN employee_id BIGINT NULL COMMENT ''独立消息员工 ID'' AFTER user_id',
    'SELECT 1');
PREPARE stmt_session FROM @session_alter;
EXECUTE stmt_session;
DEALLOCATE PREPARE stmt_session;

INSERT IGNORE INTO message_department (name, status, sort_order, created_at, updated_at)
VALUES ('C单', 1, 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('打包', 1, 20, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 后台消息部门/员工查询权限沿用 system:message:manage。
INSERT IGNORE INTO sys_permission(permission_code, permission_name, system_code, type, path)
VALUES ('system:message:manage', '消息提醒管理', 'system', 'api', '/api/message/admin/**');

