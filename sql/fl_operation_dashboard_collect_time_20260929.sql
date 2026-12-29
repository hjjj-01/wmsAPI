-- 运营驾驶舱：记录发货单完成集货的真实业务时间。
-- 执行前仅备份 wms_tools_db 中 fl_ 前缀的表和视图。
ALTER TABLE fl_ship_order_table
    ADD COLUMN collect_time DATETIME NULL COMMENT '集货完成时间' AFTER create_time;

