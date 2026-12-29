-- 出库管理的时间筛选/展示使用来源生产单时效开始时间。
CREATE OR REPLACE VIEW fl_out_storage_view AS
SELECT o.fl_out_storage_id,
       o.out_storage_code,
       o.fl_source_no_id,
       s.source_no,
       o.complete,
       o.create_time,
       o.create_operator,
       s.plan_order_date,
       s.target_style,
       s.`count`
FROM fl_out_storage_table o
JOIN fl_source_no_table s ON s.fl_source_no_id = o.fl_source_no_id;
