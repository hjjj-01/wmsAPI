-- 考试成绩加权迁移：理论40% + 实操60%
-- 实操分由后台线下录入，最终分保存到 final_score，同时兼容旧 score 字段。
SET NAMES utf8mb4;
USE wms_tools_db;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='exam_record' AND column_name='theory_score')=0,
  'ALTER TABLE exam_record ADD COLUMN theory_score INT NOT NULL DEFAULT 0 COMMENT ''理论题得分'' AFTER score','SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='exam_record' AND column_name='practical_score')=0,
  'ALTER TABLE exam_record ADD COLUMN practical_score INT NOT NULL DEFAULT 0 COMMENT ''线下实操得分'' AFTER theory_score','SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='exam_record' AND column_name='final_score')=0,
  'ALTER TABLE exam_record ADD COLUMN final_score INT NOT NULL DEFAULT 0 COMMENT ''理论40%+实操60%最终得分'' AFTER practical_score','SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql := IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='exam_record' AND column_name='essay_graded')=0,
  'ALTER TABLE exam_record ADD COLUMN essay_graded TINYINT NOT NULL DEFAULT 0 COMMENT ''问答题是否已完成评分'' AFTER final_score','SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 旧记录回填：理论分取非实操答案，实操分取已有实操记录；最终分四舍五入。
UPDATE exam_record r
LEFT JOIN (SELECT record_id, COALESCE(SUM(score),0) theory_score FROM exam_answer WHERE question_type <> 'practical' GROUP BY record_id) t ON t.record_id=r.id
LEFT JOIN (SELECT record_id, COALESCE(SUM(score),0) practical_score FROM exam_practical GROUP BY record_id) p ON p.record_id=r.id
SET r.theory_score=COALESCE(t.theory_score,0),
    r.practical_score=CASE WHEN COALESCE(r.practical_score,0)=0 THEN COALESCE(p.practical_score,0) ELSE r.practical_score END,
    r.essay_graded=CASE WHEN NOT EXISTS (SELECT 1 FROM exam_answer ea JOIN exam_question eq ON eq.id=ea.question_id WHERE ea.record_id=r.id AND eq.type='essay' AND ea.is_correct IS NULL) THEN 1 ELSE 0 END;
UPDATE exam_record SET final_score=ROUND(theory_score*0.4 + practical_score*0.6), score=final_score;

SELECT 'exam weighted score migration complete' AS stage;
