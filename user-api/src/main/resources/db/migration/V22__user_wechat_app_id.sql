-- 历史 OpenID 的所属小程序无法从当前配置推断，待用户再次微信登录后确认。
ALTER TABLE user_profile ADD COLUMN app_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL;
