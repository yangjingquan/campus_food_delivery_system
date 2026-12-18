ALTER TABLE merchant_product
    ADD COLUMN option_groups MEDIUMTEXT NULL,
    ADD COLUMN edit_version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE user_order_item
    ADD COLUMN base_price_cents BIGINT NULL,
    ADD COLUMN option_text MEDIUMTEXT NULL;
