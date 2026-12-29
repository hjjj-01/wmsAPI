-- ============================================================
-- 修正生产单「创建人」：把误存为登录账号的记录改成姓名（nick_name）
-- ------------------------------------------------------------
-- 背景：OMS 自动建单原先用 authentication.getName()（登录账号，如 LS4785 / admin）
--       写入 create_operator，而手工建单存的是姓名（如 蒋欢），口径不一致。
--       代码已修（LasenyunOmsTodoController.operator → PermissionService.findDisplayNameByUsername）。
--
-- 影响范围：仅 create_operator 恰好等于某个 user_table.user_name 的行，安全。
-- 执行说明：按 ① → ② → ③ 顺序，逐条选中执行；若报 4031 是连接空闲断开，重连后立刻执行即可。
-- ============================================================

-- ① 先看将被改动的记录（确认无误再执行 ②）
SELECT s.fl_source_no_id, s.source_no, s.create_operator AS 当前创建人, u.nick_name AS 将改为
FROM fl_source_no_table s
JOIN user_table u ON u.user_name = s.create_operator
LIMIT 50;


-- ② 执行修正
UPDATE fl_source_no_table s
JOIN user_table u ON u.user_name = s.create_operator
SET s.create_operator = u.nick_name;


-- ③ 校验：应返回 0
SELECT COUNT(*) AS 仍是账号的行数
FROM fl_source_no_table s
JOIN user_table u ON u.user_name = s.create_operator;


-- ④（可选）待办表的 built_by 同样存的是登录账号，一并改成姓名
UPDATE fl_lasenyun_oms_todo t
JOIN user_table u ON u.user_name = t.built_by
SET t.built_by = u.nick_name;

SELECT COUNT(*) AS 待办仍是账号的行数
FROM fl_lasenyun_oms_todo t
JOIN user_table u ON u.user_name = t.built_by;
