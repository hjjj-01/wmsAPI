-- 考试系统分数迁移
-- 证书分数和考官分数均为 10 分制，保存的是扣分后的剩余分数。
-- 请在考试系统使用的数据库（wms_tools_db）中执行一次。

-- 证书剩余分数：历史证书统一从 10 分开始。
ALTER TABLE exam_certificate
    ADD COLUMN certificate_score INT NOT NULL DEFAULT 10
    COMMENT '证书剩余分数（10分制，由考官扣分）'
    AFTER status;

UPDATE exam_certificate
SET certificate_score = 10
WHERE certificate_score IS NULL;

-- 考官剩余分数：仅考官账号使用；考生和管理员保持 NULL。
ALTER TABLE exam_user
    ADD COLUMN examiner_score INT NULL DEFAULT NULL
    COMMENT '考官剩余分数（10分制）'
    AFTER password;

UPDATE exam_user
SET examiner_score = 10
WHERE type = 'examiner' AND examiner_score IS NULL;

UPDATE exam_user
SET examiner_score = NULL
WHERE type <> 'examiner' OR type IS NULL;
