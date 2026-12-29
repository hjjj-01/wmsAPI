-- Execute once on databases with the existing accessory approval table.
ALTER TABLE fl_accessory_name_change
    ADD COLUMN printed_at DATETIME NULL,
    ADD COLUMN printed_by VARCHAR(255) NULL,
    ADD COLUMN printed_account VARCHAR(255) NULL;
