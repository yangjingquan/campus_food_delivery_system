# User API

Spring Boot service for the native WeChat user mini program. It shares the existing MySQL business schema with `admin-api`; its Flyway history table is separate and starts from baseline version `0` before applying user-domain migrations.

## Run locally

From `codes/`, run `./scripts/start-local.sh`. Compose registers `user-api` with Nacos and exposes its API through Gateway at `http://127.0.0.1:8082/api/user/v1`. The service uses the `local` profile, seeded sample merchants/products, stable mock login, and local-only simulated payments. For real login, save the project AppID and AppSecret in the admin console. All three roles read the current database configuration at login.

The mini program API root is `/api/user/v1`. Authenticated calls send `Authorization: Bearer <token>`.

| Route family | Purpose |
| --- | --- |
| `POST /auth/wechat`, `POST /auth/logout`, `GET /me` | Session login and user identity |
| `GET /config`, `GET /catalog` | Current fee, delivery schedule, and available merchants/products |
| `/addresses` | User-owned address list and CRUD |
| `POST /checkout` | Idempotent single-store or multi-store checkout; creates one payment record and one business order per merchant |
| `/payments/{id}` | Payment status and merchant-order split; `POST /mock-success` is local-profile only |
| `/orders` and `/orders/{id}` | User-owned merchant orders and details |
| `/orders/{id}/location` | Latest location only while the order is being delivered; stale locations are labelled |
| `/orders/{id}/aftersales`, `/aftersales/{id}` | Refund/after-sale submission and status |
| `/internal/v1/...` | Fulfillment, rider location, merchant decisions, and verified refund results; requires `X-Internal-Key` |

For delivery, the mini program uses `serverTimeMillis`, `serviceStart` and `serviceEnd` from `GET /config` alongside the merchant's `open` flag. New delivery orders are accepted from the start time up to, but excluding, the end time in Asia/Shanghai. Outside this window `POST /checkout` returns HTTP 409 for new delivery orders. Pickup still follows the merchant's own status. Retries for existing orders keep their original result.

Checkout splits a payment into one order per merchant and locks the delivery fee and both commission rules for each order. A merchant uses its own complete rule set when enabled and the platform defaults otherwise. Orders also lock the merchant and rider settlement wait settings independently. Each settlement journal event records the applied rule parameters, wait time, eligibility timestamp, and posted amount. Unpaid reservations expire using the configured timeout. Refunds close the affected merchant order. On a partial refund before rider pickup, the remaining delivery fee is refunded along with the requested food amount. The original 24-hour after-sale deadline remains fixed.

Production reads the merchant ID, merchant certificate serial and private key, WeChat Pay public key and ID, API v3 key, and HTTPS callback URL from the admin-managed configuration. Set `USER_PAYMENT_MODE=wechat` after deploying this version and verifying the channel. The payment callback path is `/api/user/v1/payments/wechat/notify`. Checkout captures the configuration version used for payment and refund reconciliation. If callbacks from an earlier key version cannot be authenticated against the current key, order reconciliation can still use the stored version.

The mini program uses `POST /payments/{id}/prepare` to open WeChat checkout and `POST /payments/{id}/sync` to verify the result. Refunds are submitted asynchronously and reconciled by querying the same refund number. The local profile uses simulated payments and refunds.

## Package Structure (RuoYi-style)

- `controller`: business-scoped HTTP controllers (`UserAuthController`, `UserProfileController`, `UserCatalogController`, `UserAddressController`, `UserOrderController`, `UserRefundController`, `HomeBannerController`, `InternalController`). All existing URL paths and JSON request/response formats remain unchanged.
- `service` & `service/impl`: RuoYi-convention service interfaces (`I*Service`) and implementations (`*ServiceImpl`) owning business rules, transaction boundaries, scheduled settlement/refund/transfer jobs, and WeChat integrations.
- `mapper`: unified MyBatis-Plus `*Mapper` interfaces (`BaseMapper` Lambda wrappers for single-table operations and XML-backed mappers for complex queries).
- `src/main/resources/mapper/user`: parameterized `*Mapper.xml` files for multi-table joins, `UNION`, CTE pagination, `INSERT IGNORE`, `ON DUPLICATE KEY UPDATE`, `JSON_OBJECT`, `GREATEST`/`COALESCE`, and whitelisted transfer channel tables.
- `domain`, `domain/dto`, `domain/vo`: table entities in `domain/`, request/internal transfer DTO records in `domain/dto/`, and view/binary response VO records in `domain/vo/`. Dynamic payloads continue to use `Map` for backwards compatibility.
- `common/exception` & `common/utils`: global exception handler (`GlobalExceptionHandler`), `TransferResponseException`, `DeliveryProofUtils`, and `ServletAuthUtils`.
- `config`: MyBatis-Plus mapper scan configuration (`MybatisPlusConfig`).
- Root package `com.campusfood.user` keeps only `UserApiApplication`; Flyway migrations remain under `src/main/resources/db/migration`.

## Checks

```bash
mvn -o -f ../pom.xml -pl user-api -am test
python3 ../scripts/check-user-integration.py
```

The integration script creates a random temporary database and account, then removes them after checking single-store checkout, multi-store splitting, partial refund limits, the non-resetting 24-hour window, independent merchant fulfillment, and delivery-location state.

To run `PricingSettlementMysqlTest`, set `PRICING_IT_JDBC`, `PRICING_IT_USER`, and `PRICING_IT_PASSWORD` to a disposable local MySQL database named `campus_pricing_it`. The test applies the service migrations and rolls back the transaction data for each case.
