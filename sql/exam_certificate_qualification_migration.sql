-- 证书资格迁移（可重复执行）
-- 通过考试不会自动创建证书；管理员下发资格后，考生才可初始化证书。
SET SESSION wait_timeout = 28800;
SET SESSION interactive_timeout = 28800;
SET SESSION net_read_timeout = 600;
SET SESSION net_write_timeout = 600;
SET SESSION lock_wait_timeout = 600;
SET NAMES utf8mb4;
USE wms_tools_db;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'exam_record'
     AND column_name = 'certificate_eligible') = 0,
  'ALTER TABLE exam_record ADD COLUMN certificate_eligible TINYINT NOT NULL DEFAULT 0 COMMENT ''后台是否下发证书资格 0否 1是'' AFTER score',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'exam_record'
     AND index_name = 'idx_exam_record_certificate_eligible') = 0,
  'ALTER TABLE exam_record ADD INDEX idx_exam_record_certificate_eligible (certificate_eligible)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 已经存在有效证书的历史记录视为已获得资格，避免影响历史证书查看和下载。
UPDATE exam_record r
JOIN exam_certificate c
  ON c.paper_id = r.paper_id
 AND ((c.user_id IS NOT NULL AND c.user_id = r.user_id)
      OR (c.user_id IS NULL AND c.user_name = r.user_name))
 AND c.warehouse_id <=> r.warehouse_id
SET r.certificate_eligible = 1
WHERE c.status IN (1, 2);

SELECT 'certificate eligibility ready' AS stage;
SELECT certificate_eligible, COUNT(*) AS record_count
FROM exam_record
GROUP BY certificate_eligible
ORDER BY certificate_eligible;
