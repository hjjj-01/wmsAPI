-- ============================================
-- 在线考试系统数据库表结构
-- 数据库: wms_tools_db
-- ============================================

-- 1. 题目表（题库）
CREATE TABLE IF NOT EXISTS exam_question (
  id INT PRIMARY KEY AUTO_INCREMENT COMMENT '题目ID',
  type VARCHAR(20) NOT NULL COMMENT '题目类型: single(单选) multiple(多选) judge(判断) essay(问答) practical(实操)',
  title TEXT NOT NULL COMMENT '题目内容',
  options TEXT COMMENT '选项JSON数组，如 ["选项A","选项B","选项C","选项D"]',
  answer TEXT COMMENT '正确答案',
  score INT DEFAULT 10 COMMENT '默认分值',
  category VARCHAR(100) COMMENT '分类/标签',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT DEFAULT 0 COMMENT '是否删除 0否 1是',
  INDEX idx_type (type),
  INDEX idx_category (category),
  INDEX idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库表';

-- 2. 考试/试卷表
CREATE TABLE IF NOT EXISTS exam_paper (
  id INT PRIMARY KEY AUTO_INCREMENT COMMENT '考试ID',
  title VARCHAR(255) NOT NULL COMMENT '考试名称',
  duration INT DEFAULT 60 COMMENT '考试时长（分钟）',
  total_score INT DEFAULT 100 COMMENT '总分',
  pass_score INT DEFAULT 60 COMMENT '通过分数',
  status TINYINT DEFAULT 0 COMMENT '状态 0未发布 1已发布',
  question_count INT DEFAULT 0 COMMENT '题目数量',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT DEFAULT 0 COMMENT '是否删除 0否 1是',
  INDEX idx_status (status),
  INDEX idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试/试卷表';

-- 3. 试卷-题目关联表
CREATE TABLE IF NOT EXISTS exam_paper_question (
  id INT PRIMARY KEY AUTO_INCREMENT COMMENT '关联ID',
  paper_id INT NOT NULL COMMENT '考试ID',
  question_id INT NOT NULL COMMENT '题目ID',
  question_order INT DEFAULT 0 COMMENT '题目顺序',
  score INT DEFAULT 10 COMMENT '本题分值',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_paper_id (paper_id),
  INDEX idx_question_id (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷题目关联表';

-- 3.5 实操题考官记录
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

-- 4. 用户表（考生/管理员）
CREATE TABLE IF NOT EXISTS exam_user (
  id INT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  name VARCHAR(100) NOT NULL COMMENT '姓名',
  code VARCHAR(100) COMMENT '考号/工号',
  type VARCHAR(20) DEFAULT 'student' COMMENT '类型 student考生 admin管理员',
  password VARCHAR(255) COMMENT '密码（管理员用）',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_name (name),
  INDEX idx_code (code),
  INDEX idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试用户表';

-- 5. 考试记录表（成绩）
CREATE TABLE IF NOT EXISTS exam_record (
  id INT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
  paper_id INT NOT NULL COMMENT '考试ID',
  paper_title VARCHAR(255) COMMENT '考试名称',
  user_id INT COMMENT '用户ID',
  user_name VARCHAR(100) COMMENT '考生姓名',
  user_code VARCHAR(100) COMMENT '考号',
  examiner_id INT COMMENT '监考考官ID',
  examiner_name VARCHAR(100) COMMENT '监考考官姓名',
  score INT DEFAULT 0 COMMENT '得分',
  theory_score INT NOT NULL DEFAULT 0 COMMENT '理论题得分',
  practical_score INT NOT NULL DEFAULT 0 COMMENT '线下实操得分',
  final_score INT NOT NULL DEFAULT 0 COMMENT '理论40%+实操60%最终得分',
  essay_graded TINYINT NOT NULL DEFAULT 0 COMMENT '问答题是否已完成评分',
  certificate_eligible TINYINT NOT NULL DEFAULT 0 COMMENT '后台是否下发证书资格 0否 1是',
  status VARCHAR(20) DEFAULT 'completed' COMMENT '状态 in_progress考试中 completed已完成',
  start_time DATETIME COMMENT '开始时间',
  end_time DATETIME COMMENT '结束时间',
  duration_used INT COMMENT '用时（秒）',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_paper_id (paper_id),
  INDEX idx_user_id (user_id),
  INDEX idx_user_name (user_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试记录表';

-- 6. 考生答案表
CREATE TABLE IF NOT EXISTS exam_answer (
  id INT PRIMARY KEY AUTO_INCREMENT COMMENT '答案ID',
  record_id INT NOT NULL COMMENT '考试记录ID',
  question_id INT NOT NULL COMMENT '题目ID',
  question_type VARCHAR(20) COMMENT '题目类型',
  user_answer TEXT COMMENT '考生答案',
  correct_answer TEXT COMMENT '正确答案',
  is_correct TINYINT COMMENT '是否正确 0错 1对 NULL待批改',
  score INT DEFAULT 0 COMMENT '本题得分',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_record_id (record_id),
  INDEX idx_question_id (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考生答案表';

-- ============================================
-- 插入默认管理员账号（密码: admin123）
-- 明文存储，与项目现有风格保持一致
-- ============================================
INSERT INTO exam_user (name, code, type, password) VALUES
('管理员', 'admin', 'admin', 'admin123');
