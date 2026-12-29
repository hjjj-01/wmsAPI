CREATE TABLE IF NOT EXISTS pd_pda_operation_log (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    pda_no VARCHAR(32) NOT NULL,
    operator VARCHAR(255) NOT NULL,
    action VARCHAR(16) NOT NULL,
    sark VARCHAR(32) NOT NULL,
    operation_time DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_pda_operation (pda_no, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
