-- 前置：请先执行 permission_rbac_migration.sql，确保 sys_permission/sys_role_permission 已建立。
-- 消息提醒模块：后台消息、员工投递确认及员工端连接会话。
-- 执行一次即可；所有表均使用 IF NOT EXISTS，重复执行不会破坏已有记录。

CREATE TABLE IF NOT EXISTS message_notification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息 ID',
    title VARCHAR(200) NOT NULL COMMENT '消息标题',
    content TEXT NOT NULL COMMENT '消息正文',
    level VARCHAR(20) NOT NULL DEFAULT 'info' COMMENT '提示级别 info/warning/error',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1已发布 0已撤回',
    created_by INT NULL COMMENT '下发人 user_id',
    created_by_name VARCHAR(100) NULL COMMENT '下发人姓名快照',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    publish_time DATETIME NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_message_notification_status (status, deleted, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息提醒主表';

CREATE TABLE IF NOT EXISTS message_notification_recipient (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '投递记录 ID',
    notification_id BIGINT NOT NULL COMMENT '消息 ID',
    user_id INT NOT NULL COMMENT '员工 user_id',
    user_name VARCHAR(100) NULL COMMENT '员工账号快照',
    nick_name VARCHAR(100) NULL COMMENT '员工姓名快照',
    delivered_at DATETIME NULL COMMENT '员工端首次拉取时间',
    acknowledged_at DATETIME NULL COMMENT '员工点击确定时间',
    acknowledge_client_id VARCHAR(128) NULL COMMENT '确认时的客户端 ID',
    acknowledge_ip VARCHAR(64) NULL COMMENT '确认请求 IP',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_message_recipient (notification_id, user_id),
    INDEX idx_message_recipient_pending (user_id, acknowledged_at),
    INDEX idx_message_recipient_notification (notification_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息员工投递及确认记录';

CREATE TABLE IF NOT EXISTS message_client_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '会话 ID',
    user_id INT NOT NULL COMMENT '员工 user_id',
    user_name VARCHAR(100) NOT NULL COMMENT '员工账号快照',
    client_id VARCHAR(128) NOT NULL COMMENT '员工端安装实例 ID',
    device_name VARCHAR(100) NULL COMMENT '设备名称',
    client_version VARCHAR(50) NULL COMMENT '员工端版本',
    first_connected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_seen_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_ip VARCHAR(64) NULL,
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1在线/最近连接 0已断开',
    UNIQUE KEY uk_message_client_user (user_id, client_id),
    INDEX idx_message_session_user (user_id),
    INDEX idx_message_session_seen (last_seen_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工端连接会话';

-- 给现有系统管理员/超级管理员开放消息下发和确认记录查询。
INSERT IGNORE INTO sys_permission(permission_code, permission_name, system_code, type, path)
VALUES ('system:message:manage', '消息提醒管理', 'system', 'api', '/api/message/admin/**');

INSERT IGNORE INTO sys_permission(permission_code, permission_name, system_code, type, path)
VALUES ('system:page:messageAdmin', '消息提醒后台', 'system', 'menu', '/system/messageAdmin');

INSERT IGNORE INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id FROM sys_role r CROSS JOIN sys_permission p
WHERE r.role_code IN ('super_admin', 'system_admin')
  AND p.permission_code IN ('system:message:manage', 'system:page:messageAdmin');




-- ============================================================
-- 独立消息员工名单与部门（扩展部署）
-- 员工端连接服务器即自动注册，和 user_table 无关。
-- 以下内容可直接追加到已有消息迁移后执行；重复执行安全。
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
    token_hash CHAR(64) NOT NULL COMMENT '员工端 opaque token SHA-256 摘要',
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

SET @message_db_name = DATABASE();
SELECT COUNT(*) INTO @message_recipient_employee_column
  FROM information_schema.columns
 WHERE table_schema=@message_db_name AND table_name='message_notification_recipient'
   AND column_name='employee_id';
SET @message_recipient_alter = IF(@message_recipient_employee_column=0,
    'ALTER TABLE message_notification_recipient ADD COLUMN employee_id BIGINT NULL COMMENT ''独立消息员工 ID'' AFTER user_id',
    'SELECT 1');
PREPARE message_stmt_recipient FROM @message_recipient_alter;
EXECUTE message_stmt_recipient;
DEALLOCATE PREPARE message_stmt_recipient;

SELECT COUNT(*) INTO @message_session_employee_column
  FROM information_schema.columns
 WHERE table_schema=@message_db_name AND table_name='message_client_session'
   AND column_name='employee_id';
SET @message_session_alter = IF(@message_session_employee_column=0,
    'ALTER TABLE message_client_session ADD COLUMN employee_id BIGINT NULL COMMENT ''独立消息员工 ID'' AFTER user_id',
    'SELECT 1');
PREPARE message_stmt_session FROM @message_session_alter;
EXECUTE message_stmt_session;
DEALLOCATE PREPARE message_stmt_session;

INSERT IGNORE INTO message_department (name, status, sort_order, created_at, updated_at)
VALUES ('C单', 1, 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('打包', 1, 20, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

