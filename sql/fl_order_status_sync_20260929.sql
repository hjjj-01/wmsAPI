-- 辅料生产单/出库单历史状态重算（MySQL 8）
-- 执行前必须先完成所有 fl_ 前缀表的完整备份。
-- 状态：0已禁用、1待配货、2配货中、3部分配货完成、4全部配货完成、5部分发货、6完成订单。

DROP TEMPORARY TABLE IF EXISTS tmp_fl_order_status;
CREATE TEMPORARY TABLE tmp_fl_order_status (
    fl_out_storage_id INT PRIMARY KEY,
    fl_source_no_id INT NOT NULL,
    calculated_status INT NOT NULL
);

START TRANSACTION;

-- 已禁用生产单下面不应保留启用的出库单。
UPDATE fl_out_storage_table o
JOIN fl_source_no_table src ON src.fl_source_no_id = o.fl_source_no_id
SET o.complete = 0
WHERE src.complete = 0
  AND CAST(o.complete AS UNSIGNED) > 0;

-- 没有有效出库单的启用生产单回到待配货，同时修正错误的“已生成出库单”标记。
UPDATE fl_source_no_table src
LEFT JOIN fl_out_storage_table o
       ON o.fl_source_no_id = src.fl_source_no_id
      AND CAST(o.complete AS UNSIGNED) > 0
SET src.complete = 1,
    src.is_out_no = 0
WHERE src.complete > 0
  AND o.fl_out_storage_id IS NULL;

INSERT INTO tmp_fl_order_status (fl_out_storage_id, fl_source_no_id, calculated_status)
SELECT o.fl_out_storage_id,
       o.fl_source_no_id,
       CASE
           -- 全部走线下：有有效明细、无待处理明细、也没有有效拣货单。
           WHEN COALESCE(d.positive_detail_count, 0) > 0
                AND COALESCE(d.pending_detail_count, 0) = 0
                AND COALESCE(p.active_picking_count, 0) = 0
               THEN 6
           -- 所有有效拣货单都已完成并且都属于已发货的发货单。
           WHEN COALESCE(p.active_picking_count, 0) > 0
                AND COALESCE(d.pending_detail_count, 0) = 0
                AND COALESCE(p.unfinished_picking_count, 0) = 0
                AND COALESCE(u.unshipped_picking_count, 0) = 0
               THEN 6
           WHEN COALESCE(s.shipped_order_count, 0) > 0
               THEN 5
           WHEN COALESCE(p.active_picking_count, 0) > 0
                AND COALESCE(d.pending_detail_count, 0) = 0
                AND COALESCE(p.unfinished_picking_count, 0) = 0
               THEN 4
           WHEN COALESCE(p.completed_picking_count, 0) > 0
               THEN 3
           WHEN COALESCE(p.started_picking_count, 0) > 0
               THEN 2
           ELSE 1
       END AS calculated_status
FROM fl_out_storage_table o
JOIN fl_source_no_table src
  ON src.fl_source_no_id = o.fl_source_no_id
 AND src.complete > 0
LEFT JOIN (
    SELECT fl_out_storage_id,
           SUM(stock_number > 0) AS positive_detail_count,
           SUM(is_assign = 0 AND stock_number > 0) AS pending_detail_count
    FROM fl_out_storage_detail_table
    GROUP BY fl_out_storage_id
) d ON d.fl_out_storage_id = o.fl_out_storage_id
LEFT JOIN (
    SELECT fl_out_storage_id,
           SUM(complete > 0) AS active_picking_count,
           SUM(complete IN (2, 3)) AS started_picking_count,
           SUM(complete IN (1, 2, 3)) AS unfinished_picking_count,
           SUM(complete = 4) AS completed_picking_count
    FROM fl_picking_order_table
    GROUP BY fl_out_storage_id
) p ON p.fl_out_storage_id = o.fl_out_storage_id
LEFT JOIN (
    SELECT fl_out_storage_id,
           SUM(complete = 3) AS shipped_order_count
    FROM fl_ship_order_table
    GROUP BY fl_out_storage_id
) s ON s.fl_out_storage_id = o.fl_out_storage_id
LEFT JOIN (
    SELECT p.fl_out_storage_id,
           COUNT(*) AS unshipped_picking_count
    FROM fl_picking_order_table p
    WHERE p.complete > 0
      AND NOT EXISTS (
          SELECT 1
          FROM fl_ship_order_detail_table sd
          JOIN fl_ship_order_table ship
            ON ship.fl_ship_order_id = sd.fl_ship_order_id
           AND ship.complete = 3
          WHERE sd.fl_picking_order_id = p.fl_picking_order_id
      )
    GROUP BY p.fl_out_storage_id
) u ON u.fl_out_storage_id = o.fl_out_storage_id
WHERE CAST(o.complete AS UNSIGNED) > 0;

UPDATE fl_out_storage_table o
JOIN tmp_fl_order_status calculated
  ON calculated.fl_out_storage_id = o.fl_out_storage_id
SET o.complete = calculated.calculated_status;

UPDATE fl_source_no_table src
JOIN tmp_fl_order_status calculated
  ON calculated.fl_source_no_id = src.fl_source_no_id
SET src.complete = calculated.calculated_status;

COMMIT;

SELECT 'source' AS order_type, complete, COUNT(*) AS order_count
FROM fl_source_no_table
GROUP BY complete
UNION ALL
SELECT 'outbound', CAST(complete AS UNSIGNED), COUNT(*)
FROM fl_out_storage_table
GROUP BY CAST(complete AS UNSIGNED)
ORDER BY order_type, complete;

SELECT COUNT(*) AS valid_parent_child_status_mismatch
FROM fl_out_storage_table o
JOIN fl_source_no_table src ON src.fl_source_no_id = o.fl_source_no_id
WHERE CAST(o.complete AS UNSIGNED) > 0
  AND src.complete > 0
  AND CAST(o.complete AS UNSIGNED) <> src.complete;

SELECT COUNT(*) AS orphan_outbound_count
FROM fl_out_storage_table o
LEFT JOIN fl_source_no_table src ON src.fl_source_no_id = o.fl_source_no_id
WHERE src.fl_source_no_id IS NULL;
