-- 面料流水补充上架位置变更信息。
-- 旧流水允许为空；新上架流水由接口写入 old_storage_code、new_storage_code。
ALTER TABLE fabric_flow_table
    ADD COLUMN old_storage_code VARCHAR(100) NULL AFTER fabric_code,
    ADD COLUMN new_storage_code VARCHAR(100) NULL AFTER old_storage_code;
