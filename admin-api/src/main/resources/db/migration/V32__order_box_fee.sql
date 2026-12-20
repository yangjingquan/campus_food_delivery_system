-- 按商户拆单保存餐盒费合计，历史订单和自取订单为零。
ALTER TABLE business_order
    ADD COLUMN box_fee_cents BIGINT NOT NULL DEFAULT 0 CHECK (box_fee_cents >= 0);
