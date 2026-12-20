-- 商品及订单行记录每份餐盒费，改价不影响已下单的金额。
ALTER TABLE merchant_product
    ADD COLUMN box_fee_cents BIGINT NOT NULL DEFAULT 0 CHECK (box_fee_cents BETWEEN 0 AND 10000000);

ALTER TABLE user_order_item
    ADD COLUMN box_fee_cents BIGINT NOT NULL DEFAULT 0 CHECK (box_fee_cents >= 0);
