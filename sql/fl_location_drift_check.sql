-- 每条记录对应一次库位核验中的辅料；空库位使用 fl_code='' 及 EMPTY 状态。
CREATE TABLE IF NOT EXISTS fl_location_drift_check (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    batch_id CHAR(36) NOT NULL COMMENT '核验批次',
    storage_code VARCHAR(255) NOT NULL,
    fl_code VARCHAR(255) NOT NULL,
    fl_all_name VARCHAR(255) NOT NULL DEFAULT '',
    expected_number DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '提交时系统库存数量',
    fl_unit VARCHAR(255) NOT NULL DEFAULT '',
    check_status VARCHAR(20) NOT NULL COMMENT 'PRESENT/MISSING/EXTRA/EMPTY',
    operator_account VARCHAR(255) NOT NULL,
    operator_name VARCHAR(255) NOT NULL,
    check_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_drift_batch_code (batch_id, fl_code),
    KEY idx_drift_storage_time (storage_code, check_time),
    KEY idx_drift_code_time (fl_code, check_time),
    KEY idx_drift_time (check_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
