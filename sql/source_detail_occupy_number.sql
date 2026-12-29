-- 生产单明细新增「OMS占用数」列（occupy_number）
-- 说明：后端 AccessoriesRepository 启动时会自动补该列；如更倾向手动执行，先跑本文件即可（幂等，可重复执行）。
-- 背景：自动建单/核验需展示 OMS 占用数（来自 OMS 库存展开接口 occupyQty），
--       同时仓库发数（stock_number）改为取 OMS「仓库备料总数」asLoadQty。

SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'fl_source_detail_table'
      AND column_name = 'occupy_number'
);

SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE fl_source_detail_table ADD COLUMN occupy_number DECIMAL(18,4) NULL COMMENT ''OMS占用数''',
    'SELECT ''occupy_number 已存在，跳过'' AS info');

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 校验
SELECT column_name, column_type, column_comment
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'fl_source_detail_table'
  AND column_name IN ('demand', 'stock_number', 'direct_number', 'mine_number', 'occupy_number');
