-- 已有数据库执行一次：为每场考试增加自定义通过分数
ALTER TABLE exam_paper
  ADD COLUMN pass_score INT NOT NULL DEFAULT 60 COMMENT '通过分数' AFTER total_score;
