-- 仅为当前运营版本启用跨商家加收费，旧版本保留空值，订单继续使用原有快照。
ALTER TABLE operations_config
    ADD COLUMN additional_merchant_fee_cents INT DEFAULT NULL CHECK (additional_merchant_fee_cents >= 0);

UPDATE operations_config SET additional_merchant_fee_cents = 100 ORDER BY id DESC LIMIT 1;
ALTER TABLE operations_config ALTER COLUMN additional_merchant_fee_cents SET DEFAULT 100;
