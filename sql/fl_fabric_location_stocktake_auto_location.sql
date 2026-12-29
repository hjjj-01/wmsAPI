-- 已部署的面料库位盘点表执行一次。历史记录字段默认为 NULL，不补做历史移库。
ALTER TABLE fl_fabric_stocktake_item
    ADD COLUMN auto_location_action VARCHAR(20) NULL,
    ADD COLUMN auto_location_from VARCHAR(255) NULL,
    ADD COLUMN auto_location_to VARCHAR(255) NULL,
    ADD COLUMN auto_location_time DATETIME NULL,
    ADD COLUMN auto_location_note VARCHAR(500) NULL;
