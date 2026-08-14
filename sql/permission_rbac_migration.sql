-- 权限控制：统一用户表 user_table，fl/system 共用 RBAC。
CREATE TABLE IF NOT EXISTS sys_role (
    id INT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(64) NOT NULL UNIQUE,
    role_name VARCHAR(100) NOT NULL,
    system_code VARCHAR(32) NOT NULL,
    status TINYINT NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS sys_permission (
    id INT PRIMARY KEY AUTO_INCREMENT,
    permission_code VARCHAR(128) NOT NULL UNIQUE,
    permission_name VARCHAR(100) NOT NULL,
    system_code VARCHAR(32) NOT NULL,
    type VARCHAR(20) NOT NULL DEFAULT 'api',
    path VARCHAR(255),
    status TINYINT NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id INT NOT NULL,
    role_id INT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_sys_user_role_user FOREIGN KEY (user_id) REFERENCES user_table(user_id),
    CONSTRAINT fk_sys_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role(id)
);

CREATE TABLE IF NOT EXISTS sys_role_permission (
    role_id INT NOT NULL,
    permission_id INT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_sys_role_permission_role FOREIGN KEY (role_id) REFERENCES sys_role(id),
    CONSTRAINT fk_sys_role_permission_permission FOREIGN KEY (permission_id) REFERENCES sys_permission(id)
);

INSERT IGNORE INTO sys_role(role_code, role_name, system_code) VALUES
('super_admin', '超级管理员', 'all'),
('fl_admin', 'FL管理员', 'fl'),
('system_admin', 'System管理员', 'system');

INSERT IGNORE INTO sys_permission(permission_code, permission_name, system_code, type, path) VALUES
('fl:user:list', 'FL用户列表', 'fl', 'api', '/api/fl/selectUserlList'),
('fl:user:create', 'FL新增用户', 'fl', 'api', '/api/fl/Register'),
('fl:user:disable', 'FL禁用用户', 'fl', 'api', '/api/fl/updateUserStatus'),
('system:user:list', 'System用户列表', 'system', 'api', '/api/fl/selectUserlList'),
('system:user:create', 'System新增用户', 'system', 'api', '/api/fl/Register'),
('system:user:disable', 'System禁用用户', 'system', 'api', '/api/fl/updateUserStatus'),
('system:auth:manage', '权限管理', 'system', 'api', '/api/auth/admin/**'),
('system:page:btocMain', 'C单拣货主页', 'system', 'menu', '/system/btocMain'),
('system:page:btocMaining', 'C单拣货记录', 'system', 'menu', '/system/btocMaining'),
('system:page:pdaPackSkuRecord', 'PDA打包记录', 'system', 'menu', '/system/pdaPackSkuRecord'),
('system:page:outLendMain', '出库借用登记', 'system', 'menu', '/system/outLendMain'),
('system:page:repackMain', '预压核验', 'system', 'menu', '/system/repackMain'),
('system:page:PDrepairMain', '车工返工', 'system', 'menu', '/system/PDrepairMain'),
('system:page:YYrepairMain', '雅艺返工', 'system', 'menu', '/system/YYrepairMain'),
('system:page:examAdmin', '考试管理', 'system', 'menu', '/system/examAdmin'),
('system:page:storageRecordMain', '库位登记', 'system', 'menu', '/system/storageRecordMain'),
('system:page:exceptionMain', '异常登记', 'system', 'menu', '/system/exceptionMain'),
('system:page:repairMain', '不良操作', 'system', 'menu', '/system/repairMain'),
('system:page:moreMain', '多货后台', 'system', 'menu', '/system/moreMain'),
('system:page:fullInspectionHandoverAdmin', '全检交接', 'system', 'menu', '/system/fullInspectionHandoverAdmin'),
('system:page:lendMain', '外借登记', 'system', 'menu', '/system/lendMain'),
('system:page:qaCrawlMain', 'QA不良爬取', 'system', 'menu', '/system/qaCrawlMain'),
('system:page:hrMain', '面试后台', 'system', 'menu', '/system/hrMain'),
('system:page:feishuTest', '飞书测试', 'system', 'menu', '/system/feishuTest'),
('system:page:timingProjects', '计时项目', 'system', 'menu', '/system/timingProjects'),
('system:page:timingSummary', '计时汇总', 'system', 'menu', '/system/timingSummary'),
('system:page:userManage', '用户管理', 'system', 'menu', '/system/userManage'),
('system:page:permissionManage', '权限管理', 'system', 'menu', '/system/permissionManage');

-- 首次部署可按需把现有管理员用户绑定到角色；请将 1 替换为实际 user_id。
-- INSERT IGNORE INTO sys_user_role(user_id, role_id)
-- SELECT 1, id FROM sys_role WHERE role_code = 'super_admin';

-- 超级管理员拥有当前及后续新增的全部权限（执行迁移时初始化已有权限）。
INSERT IGNORE INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id FROM sys_role r CROSS JOIN sys_permission p WHERE r.role_code = 'super_admin';

INSERT IGNORE INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p ON p.system_code = 'fl'
WHERE r.role_code = 'fl_admin';

INSERT IGNORE INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p ON p.system_code = 'system'
WHERE r.role_code = 'system_admin';
