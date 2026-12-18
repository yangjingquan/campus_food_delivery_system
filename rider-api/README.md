# 骑手端接入

小程序工程位于 `miniprograms/user`，骑手端在 `rider` 分包，AppID 沿用「寝食记」的 `wxb2ef21a4d9800f4e`。服务名为 `rider-api`，端口 8084，网关入口为 `/api/rider/v1`。管理员端保存的统一小程序配置与 `WECHAT_USER_APP_ID` 一致时，服务使用共享主密钥文件解密 AppSecret。

## 启动与联调

1. 使用 Java 21+、MySQL 8 和 Nacos。各服务共享业务库。先启动 `admin-api`，再启动 `user-api` 和 `merchant-api`，最后启动 `rider-api`、网关。Flyway 会应用各自的迁移。
2. 设置 `RIDER_USER_API_URL`、`RIDER_ADMIN_API_URL`、`USER_API_INTERNAL_KEY`、`INTERNAL_API_KEY` 和 `WECHAT_MASTER_KEY_FILE`。生产 Compose 已映射对应配置。部署时使用同一版本的管理端前后端、用户服务、骑手服务及网关。
3. 在微信开发者工具导入小程序目录。联调本机网关时，把 `utils/rider/config.js` 的 `develop` 地址改为 `http://127.0.0.1:8082`。发布前在微信公众平台配置 HTTPS 请求及上传域名、隐私保护指引和位置权限。
4. 在共享库的 `delivery_destination` 中录入楼栋名称及 GCJ-02 坐标，名称与用户订单楼栋字段一致。缺少坐标时仍可按文字地址配送。骑手端处于前台时每 20 秒为仍在配送的订单更新位置，服务端默认 60 秒后标记位置过期。定位拒绝时暂停扫码领取并提示打开授权。
5. 配送提醒需要统一小程序的骑手订阅模板。配置 `RIDER_REMINDER_TEMPLATE_ID`、`RIDER_REMINDER_TIME_FIELD`、`RIDER_REMINDER_MESSAGE_FIELD`，其中字段名取自获批模板。一次授权用于一条通知，服务按后台提醒间隔、骑手可配送时段和实际待领取数发送。
6. 微信商家转账需实际商户号已开通相应场景，并绑定统一小程序 AppID。在 `user-api` 配置 `RIDER_TRANSFER_SCENE_ID` 和 `RIDER_TRANSFER_SCENE_REPORTS`（已获批场景要求的 `info_type` 与 `info_content` 对象数组）。渠道按原申请查单，结果未知时保留冻结；渠道明确失败时沿用管理员端解冻规则。渠道状态以微信签名响应为准。[发起转账](https://pay.wechatpay.cn/doc/v3/merchant/4012716434) · [查单](https://pay.wechatpay.cn/doc/v3/merchant/4012716437)

## 提现待打款排查

- 骑手单笔提现最低 ¥0.10，小于下限的金额继续保留为可用余额。旧单若已获批且未发起渠道转账，可自动退回。已提交的小额旧单须有微信拒绝记录，并在查单时效内对原单验签确认查无记录后才退回；渠道状态存疑时继续保留冻结。
- 审核通过后由 `user-api` 的定时任务处理。管理员端的「处理说明」会指出场景报备、签名材料或骑手身份配置缺失。
- 生产环境在 `/opt/campus-food/.env` 填写微信商户平台获批的场景 ID 和报备 JSON，发布包含转账任务的 `user-api` 并重建容器以加载变量。先核对待打款申请，因为满足条件的已审核骑手申请会自动提交。
- 佣金报酬场景（`1005`）使用报备 JSON 中的「岗位类型」。每笔申请的「报酬说明」由任务按北京时间的申请时间生成，例如 `2026-11-21 16:34配送费提现`。报备 JSON 仍需保留「报酬说明」字段。
- 管理员端「微信设置」需保存与骑手身份一致的统一小程序 AppID、商户号、证书序列号、商户私钥和微信支付公钥。转账任务使用共享加密主密钥文件，并通过查单同步状态。
- 当渠道返回待用户确认，骑手在小程序「钱包 → 提现记录」确认收款。可按原提现编号查单，商户转账单号为申请编号去掉开头的 `W`。

## 端侧 API

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| POST | `/auth/login` | 以微信登录 code 换取骑手会话 |
| GET | `/profile` | 读取本人档案与审核状态 |
| POST | `/profile/application` | 提交资料和学生证 multipart 文件 |
| GET | `/batches` | 查看批次、待领取数及待领餐列表 |
| POST | `/batches/subscription` | 记录提醒授权 |
| POST | `/pickup` | 逐单领取小票上的二维码 |
| GET | `/orders?scope=active\|history\|income` | 查询本人配送及结算记录 |
| GET | `/orders/{id}` | 查询本人订单、售后和配送详情 |
| GET | `/orders/{id}/delivery-photo` | 查看本人已送达订单的送达照片 |
| POST | `/orders/{id}/complete` | 上传送达照片并确认送达，multipart 字段 `photo`，JPEG/PNG，最大 4 MB |
| POST | `/orders/{id}/location` | 上传该单定位 |
| GET | `/finance` | 查询本人收益和账户余额 |
| GET / POST | `/withdrawals` | 查询记录或提交幂等提现申请 |
| GET | `/withdrawals/{id}` | 查询审核、渠道结果和收款参数 |

除登录外，请求使用骑手 Bearer 会话。位置、送达和提现金额分别由交易服务及管理员账本处理。学生证图片由数据库保存，仅授权管理员可通过管理端查看。

## Package Structure (RuoYi-style)

- `controller`: business-scoped HTTP controllers (`RiderAuthController`, `RiderProfileController`, `RiderBatchController`, `RiderOrderController`, `RiderFinanceController`). All existing URL paths (`/api/rider/v1/...`), headers, multipart fields, and JSON payloads remain unchanged.
- `service` & `service/impl`: RuoYi-convention service interfaces (`IRiderIdentityService`, `IRiderOrderService`, `IRiderFinanceService`, `IRiderReminderService`, `IWechatService`, `IDomainClient`) and implementations (`*ServiceImpl` / `DomainClientImpl`) owning business rules, transactions, scheduled cleanup/reminder jobs, WeChat integration, and internal domain HTTP calls.
- `mapper`: unified MyBatis-Plus `*Mapper` interfaces (`BaseMapper` Lambda wrappers for single-table operations and XML-backed mappers for complex queries).
- `src/main/resources/mapper/rider`: parameterized `*Mapper.xml` files for joins, `COALESCE`/`GREATEST` settlement calculations, `FOR UPDATE` locking, `ON DUPLICATE KEY UPDATE` upserts, and binary BLOB reads/writes.
- `domain`, `domain/dto`, `domain/vo`: table entities in `domain/`, request DTO records (`LoginRequest`, `WithdrawalRequest`) in `domain/dto/`, and binary view VO records (`DeliveryPhotoVo`) in `domain/vo/`.
- `common/exception` & `common/utils`: global exception handler (`GlobalExceptionHandler`), `ServletAuthUtils`, `Inputs`, and `DeliveryAvailability`.
- `config`: MyBatis-Plus mapper scan configuration (`MybatisPlusConfig`).
- Root package `com.campusfood.rider` keeps only `RiderApiApplication`; Flyway migrations remain under `src/main/resources/db/migration`.
