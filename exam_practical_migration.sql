-- 已有数据库执行一次
CREATE TABLE IF NOT EXISTS exam_practical (
  id INT PRIMARY KEY AUTO_INCREMENT,
  record_id INT NOT NULL,
  question_id INT NOT NULL,
  examiner_id INT,
  score INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'pending',
  photos TEXT,
  remark TEXT,
  completed_at DATETIME,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_record_question (record_id, question_id),
  INDEX idx_practical_record (record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实操题考官评分记录';

ALTER TABLE exam_record
  ADD COLUMN examiner_id INT NULL COMMENT '监考考官ID' AFTER user_code,
  ADD COLUMN examiner_name VARCHAR(100) NULL COMMENT '监考考官姓名' AFTER examiner_id;
