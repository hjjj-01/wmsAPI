-- ============================================
-- 全检交接系统 - 数据库建表脚本
-- ============================================

-- 交接单主表
CREATE TABLE IF NOT EXISTS full_inspection_handover (
    id INT AUTO_INCREMENT PRIMARY KEY,
    handover_no VARCHAR(50) NOT NULL COMMENT '交接单号',
    status INT DEFAULT 0 COMMENT '0=待作业 1=作业中 2=已完成',
    total_count INT DEFAULT 0 COMMENT '入库单总数',
    completed_count INT DEFAULT 0 COMMENT '已完成入库单数',
    create_time VARCHAR(50) COMMENT '创建时间',
    update_time VARCHAR(50) COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '0=正常 1=已删除',
    INDEX idx_handover_no (handover_no),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全检交接单主表';

-- 交接单入库单明细
CREATE TABLE IF NOT EXISTS full_inspection_handover_item (
    id INT AUTO_INCREMENT PRIMARY KEY,
    handover_id INT NOT NULL COMMENT '交接单ID',
    handover_no VARCHAR(50) NOT NULL COMMENT '交接单号',
    storage_no VARCHAR(50) COMMENT '入库单号',
    piece_count INT DEFAULT 0 COMMENT '件数',
    style_no VARCHAR(100) COMMENT '款号',
    other_info VARCHAR(500) COMMENT '其他信息',
    status INT DEFAULT 0 COMMENT '0=未完成 1=已完成',
    complete_time VARCHAR(50) COMMENT '完成时间',
    complete_operator VARCHAR(50) COMMENT '完成操作人',
    create_time VARCHAR(50) COMMENT '创建时间',
    deleted INT DEFAULT 0 COMMENT '0=正常 1=已删除',
    INDEX idx_handover_id (handover_id),
    INDEX idx_handover_no (handover_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全检交接单-入库单明细';

-- 环节登记表
CREATE TABLE IF NOT EXISTS full_inspection_handover_register (
    id INT AUTO_INCREMENT PRIMARY KEY,
    handover_id INT NOT NULL COMMENT '交接单ID',
    handover_no VARCHAR(50) NOT NULL COMMENT '交接单号',
    stage VARCHAR(20) NOT NULL COMMENT '环节: before_repair/after_repair/taken_away',
    location VARCHAR(200) COMMENT '位置',
    photos TEXT COMMENT '照片URL(分号分隔)',
    register_time VARCHAR(50) COMMENT '登记时间',
    operator VARCHAR(50) COMMENT '操作人',
    create_time VARCHAR(50) COMMENT '创建时间',
    deleted INT DEFAULT 0 COMMENT '0=正常 1=已删除',
    INDEX idx_handover_id (handover_id),
    INDEX idx_handover_no (handover_no),
    INDEX idx_stage (stage)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全检交接环节登记表';
