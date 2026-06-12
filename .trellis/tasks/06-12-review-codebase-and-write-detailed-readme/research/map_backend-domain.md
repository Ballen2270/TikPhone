# TikPhone Backend Business Domain Map

Server: Spring Boot, port `8080`, context-path `/` (`backend/tikphone-app/src/main/resources/application.yml:2-4`). All entities use MyBatis-Plus; `BaseEntity` (tikphone-common) provides `id`, `createTime`, `updateTime`, `createdBy`, `updatedBy`, `isDeleted` (`@TableLogic`), `version` (optimistic lock). Public (no-auth) paths in `SecurityConfig.java:36-44` (tikphone-app): `/api/v1/auth/**`, `/t/**`, `/api/v1/tiktok/auth/callback`, swagger paths.

---

## 1. Module `tikphone-crm` (`backend/tikphone-crm`)

### Controllers

**`CustomerController`** — base `@RequestMapping("/api/v1/customers")` (`controller/CustomerController.java:19`)
| Method | Path | Purpose | Key params |
|---|---|---|---|
| GET | `/api/v1/customers` | Paginated customer list with filters | `page=1`, `size=20`, `keyword` (name/phone/customerNo LIKE), `status`, `level`, `assignedUserId`, `sourcePlatform`, `orgId`, `inPool` |
| GET | `/api/v1/customers/{id}` | Customer detail incl. needs | `id` |
| POST | `/api/v1/customers` | Create customer (defaults orgId to current) | body `Customer` (optionally nested `need`) |
| PUT | `/api/v1/customers/{id}` | Update customer | body `Customer` |
| DELETE | `/api/v1/customers/{id}` | Logical delete (`isDeleted=1`) | `id` |
| PUT | `/api/v1/customers/{id}/status` | Sales-funnel status transition | `status` (1–10) |
| PUT | `/api/v1/customers/{id}/level` | Set level | `level` (S/A/B/C/D/X) |
| PUT | `/api/v1/customers/{id}/assign` | Assign to sales user (logs `ASSIGN`) | `userId` |
| POST | `/api/v1/customers/batch-assign` | Batch assign (logs `BATCH_ASSIGN`) | body `List<Long>` customerIds, `userId` |
| GET | `/api/v1/customers/pool` | List public-pool customers (`isInPool=1`) | `page`, `size` |
| POST | `/api/v1/customers/{id}/reclaim` | Manually reclaim to pool (logs `RECLAIM`) | `id` |
| GET | `/api/v1/customers/{id}/needs` | Get customer needs | `id` |
| PUT | `/api/v1/customers/{id}/needs` | Upsert customer needs | body `CustomerNeed` |

Permissions: `crm:customer:view/add/edit/delete/assign`.

**`FollowUpController`** — `@RequestMapping("/api/v1/follow-ups")` (`controller/FollowUpController.java:17`)
| Method | Path | Purpose | Key params |
|---|---|---|---|
| GET | `/api/v1/follow-ups` | List follow-up records | `page`, `size`, `customerId`, `type`, `executorId`, `startDate`, `endDate` (note: startDate/endDate accepted but **not applied** in `FollowUpService.listFollowUps`) |
| POST | `/api/v1/follow-ups` | Create follow-up; updates customer lastContactTime/nextFollowUpTime; sets status→2 (CONTACTED) | body `FollowUpRecord` |
| GET | `/api/v1/follow-ups/reminders` | Today's reminders (records with `nextFollowUpTime` in today, filtered to current user) | `page`, `size` |
| GET | `/api/v1/follow-ups/overdue` | Customers with `nextFollowUpTime < now` | `page`, `size` |

**`QuotationController`** — `@RequestMapping("/api/v1/quotations")` (`controller/QuotationController.java:22`); no service layer, mapper direct
| Method | Path | Purpose | Key params |
|---|---|---|---|
| GET | `/api/v1/quotations` | List quotations | `page`, `size`, `customerId`, `status` |
| POST | `/api/v1/quotations` | Create quotation; no `QT-yyyyMMdd-NNN`, status=1 (Valid), defaults executorId/orgId | body `Quotation` |
| PUT | `/api/v1/quotations/{id}/status` | Update quotation status | `status` (1=Valid, 2=Expired, 3=Converted, 4=Rejected) |

**`AppointmentController`** — `@RequestMapping("/api/v1/appointments")` (`controller/AppointmentController.java:23`); mapper direct
| Method | Path | Purpose | Key params |
|---|---|---|---|
| GET | `/api/v1/appointments` | List appointments | `page`, `size`, `orgId`, `status`, `date` (accepted but unused) |
| POST | `/api/v1/appointments` | Create; no `APT-yyyyMMdd-NNN`, status=1 (Pending) | body `Appointment` |
| PUT | `/api/v1/appointments/{id}/status` | Update status | `status` (1=Pending, 2=Confirmed, 3=Visited, 4=No-show, 5=Cancelled) |
| GET | `/api/v1/appointments/today` | Today's appointments | `page`, `size` |

### Services & business logic

**`CustomerService`** (`service/CustomerService.java`, extends `ServiceImpl<CustomerMapper, Customer>`):
- `createCustomer` (:86): phone uniqueness check → `CUSTOMER_PHONE_EXISTS`; defaults: `customerNo=CUS-yyyyMMdd-NNN` (in-memory `AtomicInteger`, resets on restart), `customerStatus=1` (NEW), `customerLevel="C"`, `reminderLevel=0`, `isInPool=0`, `reclaimCount=0`, first/lastContactTime=now; nested need persisted.
- `updateStatus` (:133): sets status + `lastContactTime=now` (no transition validation).
- `assignCustomer` (:161): sets `assignedUserId`, `assignedTime=now`, `isInPool=0`, `poolEnterTime=null`; inserts `customer_assignment_log` row (reason `ASSIGN`/`BATCH_ASSIGN`).
- `reclaimToPool` (:190): clears assignment, `isInPool=1`, `poolEnterTime=now`, `reclaimCount++`, logs `RECLAIM`.
- `claimFromPool` (:220): exists in service (sets assignment, resets `reminderLevel=0`, logs `CLAIM`) but **has no controller endpoint** — sales cannot claim from pool via API.

**`FollowUpService`** (`service/FollowUpService.java`):
- `createFollowUp` (:48): saves record, updates customer `lastContactTime=now`, `lastFollowUpId`, `nextFollowUpTime` (if provided → resets `reminderLevel=0`), forces `customerStatus=2`.
- `getTodayReminders` (:71), `getOverdueFollowUps` (:88) — query-based reminder views.

### Scheduled jobs (live in `tikphone-app` module, operate on CRM entities)
- **`FollowUpReminderJob`** — `/Users/yanjoy/codeWorkSpace/vscode/TikPhone/backend/tikphone-app/src/main/java/com/tikphone/job/FollowUpReminderJob.java`. `@Scheduled(fixedRate = 30*60*1000)` (every 30 min), `@SchedulerLock(name="followUpReminder", lockAtMostFor="10m")`. Escalates `customer.reminderLevel` when `nextFollowUpTime` is overdue and not in pool: overdue 24h: level 0→1 ("24H"); 72h: 1→2 ("72H"); 7d: 2→3 ("7D" 重点回访); 15d: 3→4 ("15D" 长期跟进池). Sets `lastReminderTime`. Note: only escalates the flag; no notification dispatch.
- **`CustomerPoolReclaimJob`** — `tikphone-app/src/main/java/com/tikphone/job/CustomerPoolReclaimJob.java`. `@Scheduled(fixedRate = 60*60*1000)` (hourly), `@SchedulerLock(name="customerPoolReclaim", lockAtMostFor="10m")`. Reclaims assigned customers (`isInPool=0`, `assignedUserId NOT NULL`) with `lastContactTime` older than threshold: 24h → reason `24H_NO_CONTACT`; 48h → reason `48H_NO_FOLLOWUP`. Sets `isInPool=1`, `reclaimCount++`, logs to `customer_assignment_log`. **Implementation quirk**: both rules filter on the same `lastContactTime` column, so the 48h pass is fully subsumed by the 24h pass (48h rule never finds anything new). **Auto re-assignment to another sales is NOT implemented** — reclaimed customers sit in the pool until manual `/assign`.
- Scheduling enabled via `@EnableScheduling` (`tikphone-app/.../TikPhoneApplication.java:11`) + ShedLock `@EnableSchedulerLock(defaultLockAtMostFor="10m")` (`tikphone-app/.../config/ShedLockConfig.java:16`).

### Entities (tables from V2__init_crm_tables.sql)
| Entity | `@TableName` | Key fields / enums |
|---|---|---|
| `Customer` | `customer` | `customerNo`, `phone` (WhatsApp no.), `region`, `sourcePlatform` (default `tiktok`; tiktok/whatsapp/referral/walk_in), `sourceAccount`, `sourceVideo`, `assignedUserId`, `assignedTime`, `orgId`, `customerStatus` TINYINT `1=新客户,2=已联系,3=需求确认,4=已报价,5=分期审核中,6=预约到店,7=已到店,8=已成交,9=未成交,10=失联`, `customerLevel` CHAR(1) `S/A/B/C/D/X (X=Blacklist)`, `firstContactTime`, `lastContactTime`, `lastFollowUpId`, `nextFollowUpTime`, `reminderLevel` `0=none,1=24h,2=72h,3=7d,4=15d`, `lastReminderTime`, `isInPool`, `poolEnterTime`, `reclaimCount` |
| `CustomerNeed` | `customer_need` | `intendedModel`, `intendedBrand`, `color`, `storage`, `budgetMin/Max` (NGN), `paymentType` `1=Full,2=Installment`, `downPayment`, `installmentTerms` (3/6/12), `hasTradeIn`, `tradeInModel`, `tradeInValue` |
| `FollowUpRecord` | `follow_up_record` | `followUpType` `1=Phone,2=WhatsApp,3=Store,4=Home`, `content`, `customerFeedback`, `executorId`, `followUpTime`, `nextFollowUpTime` |
| `Quotation` | `quotation` | `quotationNo`, `customerId`, `phoneStockId`, `modelName`, `quotedPrice`, `paymentType`, `validUntil`, `status` `1=Valid,2=Expired,3=Converted,4=Rejected`, `executorId`, `orgId` |
| `Appointment` | `appointment` | `appointmentNo`, `appointmentTime`, `appointmentType` `1=Experience,2=View phone,3=Installment`, `receiverId`, `status` `1=Pending,2=Confirmed,3=Visited,4=No-show,5=Cancelled` |
| `CustomerAssignmentLog` | `customer_assignment_log` | `fromUserId`, `toUserId`, `reason` (ASSIGN/RECLAIM/RESIGN/TRANSFER + runtime values BATCH_ASSIGN/CLAIM/24H_NO_CONTACT/48H_NO_FOLLOWUP), `assignedAt` |

---

## 2. Module `tikphone-sales` (`backend/tikphone-sales`)

### Controllers

**`SalesOrderController`** — `@RequestMapping("/api/v1/orders")` (`controller/SalesOrderController.java:16`)
| Method | Path | Purpose | Key params |
|---|---|---|---|
| GET | `/api/v1/orders` | List orders (org-scoped) | `page`, `size`, `status`, `customerId`, `salesUserId` |
| POST | `/api/v1/orders` | Create order; `ORD-yyyyMMdd-NNN`, status=1 | body `SalesOrder` |
| PUT | `/api/v1/orders/{id}/status` | Update order status | `status` |

Order flow: create → status `1=Pending → 2=Deposit paid → 3=Installment pending → 4=Closed / 5=Cancelled` — transitions are **manual, unvalidated** (`SalesOrderService.updateStatus:47`). Creating/closing an order does **not** touch inventory or customer status (no cross-module wiring).

**`InstallmentController`** — `@RequestMapping("/api/v1/installments")` (`controller/InstallmentController.java:19`)
| Method | Path | Purpose | Key params |
|---|---|---|---|
| GET | `/api/v1/installments` | List contracts | `page`, `size`, `status`, `customerId` |
| GET | `/api/v1/installments/{id}` | Contract detail | `id` |
| POST | `/api/v1/installments` | Create contract + auto-generate payment schedule | body `InstallmentContract` |
| GET | `/api/v1/installments/{id}/payments` | Payment schedule (ordered by periodNumber) | `id` |
| POST | `/api/v1/installments/{id}/payments` | Record a payment | body `InstallmentPayment` |
| GET | `/api/v1/installments/overdue` | Overdue contracts (`status IN (2,4)` AND `nextPaymentDate < now`) | `page`, `size` |

Installment flow (`InstallmentService`):
- `createContract` (:49): `contractNo=INST-yyyyMMdd-NNN`, `status=1` (Reviewing), `paidAmount=0`, `remainingPayments=terms`; inserts `terms` × `installment_payment` rows (periodNumber 1..terms, `amount=monthlyPayment`, `status=1` Pending). **No due dates set on schedule rows; `nextPaymentDate` only if client supplies it.**
- `recordPayment` (:74): inserts a **new** payment row with `status=2` (Paid) (does not mark the pending schedule row), adds to `paidAmount`, decrements `remainingPayments`, sets contract `status=3` (Settled) when `remainingPayments<=0`. `nextPaymentDate` is never advanced.
- **No auto dunning/催款 scheduled job** — only the `/overdue` query.

**`DashboardController`** — `@RequestMapping("/api/v1/dashboard")` (`controller/DashboardController.java:28`); permission `dashboard:view`; boss (`SecurityUtil.isBoss()`) sees all orgs, others are org-scoped. Depends directly on CRM's `CustomerMapper`.
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/dashboard/summary` | Today's KPIs: `newCustomers`, `contactedCustomers` (status>=2, lastContactTime today), `uncontactedCustomers` (status=1 & assigned), `followUpCustomers` (nextFollowUpTime today), `appointmentCustomers` (status>=6, lastContactTime today), `closedOrders` (order status=4 today), `salesAmount` (sum totalAmount), plus `statusDistribution`, `levelDistribution`, `sourceDistribution`, `totalCustomers`, `inPool` |
| GET | `/api/v1/dashboard/trends?days=7` | Per-day newCustomers + salesAmount for last N days |
| GET | `/api/v1/dashboard/sales-ranking?limit=10` | Month-to-date ranking by closed-order amount per `salesUserId` (returns userId, salesAmount, orderCount) |
| GET | `/api/v1/dashboard/source-stats` | Customers grouped by `sourcePlatform` and top-10 `sourceAccount` |
| GET | `/api/v1/dashboard/funnel` | Funnel counts for stages 新客户/已联系/需求确认/已报价/分期审核/预约到店/已到店/已成交 (status codes 1–8) |

### Entities (tables from V4__init_sales_tables.sql)
| Entity | `@TableName` | Key fields / enums |
|---|---|---|
| `SalesOrder` | `sales_order` | `orderNo`, `customerId`, `orgId`, `phoneStockId`, `imei` (snapshot), `modelName` (snapshot), `totalAmount`, `paymentType` `1=Full,2=Installment`, `installmentId`, `salesUserId`, `status` `1=Pending,2=Deposit paid,3=Installment pending,4=Closed,5=Cancelled`, `paidAmount`, `orderTime` |
| `InstallmentContract` | `installment_contract` | `contractNo`, `orderId`, `customerId`, `orgId`, `modelName`, `platform` (e.g. MTN MoMo, PalmPay), `totalAmount`, `downPayment`, `remainingAmount`, `terms`, `monthlyPayment`, `paidAmount`, `remainingPayments`, `nextPaymentDate`, `status` `1=Reviewing,2=Active,3=Settled,4=Overdue,5=Defaulted` |
| `InstallmentPayment` | `installment_payment` | `contractId`, `periodNumber`, `amount`, `paymentDate`, `paymentMethod`, `status` `1=Pending,2=Paid,3=Overdue,4=Waived` |
| `EmployeeDailyStat` | `employee_daily_stat` | `userId`, `orgId`, `statDate`, `newCustomers`, `repliedCustomers`, `followedCustomers`, `visitedCustomers`, `closedCustomers`, `salesAmount` — **entity + `EmployeeDailyStatMapper` only; nothing reads or writes it (dead table)** |

### Scheduled tasks in this module: none.

---

## 3. Module `tikphone-inventory` (`backend/tikphone-inventory`)

### Controllers

**`PhoneStockController`** — `@RequestMapping("/api/v1/phone-stock")` (`controller/PhoneStockController.java:18`); permission `inventory:stock:view` on all endpoints
| Method | Path | Purpose | Key params |
|---|---|---|---|
| GET | `/api/v1/phone-stock` | List stock (org-scoped) | `page`, `size`, `brand`, `model` (LIKE), `status` |
| GET | `/api/v1/phone-stock/imei/{imei}` | Lookup by IMEI | `imei` |
| POST | `/api/v1/phone-stock` | Add phone (IMEI uniqueness, status=1) | body `PhoneStock` |
| PUT | `/api/v1/phone-stock/{id}/status` | Update stock status | `status` |
| GET | `/api/v1/phone-stock/stats` | Counts: total/inStock/reserved/sold (**bug: chained `.eq` on shared wrapper makes reserved/sold queries AND multiple statuses → always 0**, `PhoneStockService.getStats:60-69`) | — |

**`StockInController`** — `@RequestMapping("/api/v1/stock-in")` (`controller/StockInController.java:24`); permission `inventory:stockin:view`
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/stock-in` | List stock-in records |
| POST | `/api/v1/stock-in` | Create stock-in: generates `SI-yyyyMMdd-NNN`, **inserts a new `phone_stock` row** (status=1 In stock, `stockInDate=today`, copies imei/brand/model/color/storage/batteryHealth/purchaseCost), links `record.phoneStockId`, inserts `stock_in_record` |

**`StockOutController`** — `@RequestMapping("/api/v1/stock-out")` (`controller/StockOutController.java:25`); permission `inventory:stockout:view`
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/stock-out` | List stock-out records |
| POST | `/api/v1/stock-out` | Create stock-out: generates `SO-yyyyMMdd-NNN`; per `outType` updates the referenced `phone_stock` row: `1=Sale` → `status=3` (Sold) + `soldOrderId=orderId`; `2=Transfer` → `orgId=targetOrgId` (status unchanged); `3=Repair` → `status=4` (In repair); `4=Return` → **no handling branch**. Inserts `stock_out_record` |

**Stock quantity model**: serialized inventory — one row per IMEI in `phone_stock`; "quantity" is implicit row count; adjustments happen only via per-unit status changes (no quantity columns, no reservation API beyond status `2=Reserved` set manually via `/status`). No link from `SalesOrder` creation to stock reservation.

### Entities (tables from V5__init_inventory_tables.sql)
| Entity | `@TableName` | Key fields / enums |
|---|---|---|
| `PhoneStock` | `phone_stock` | `imei` (unique), `brand`, `model`, `color`, `storage`, `batteryHealth` (Integer %), `purchaseCost`, `salePrice`, `orgId`, `status` `1=In stock,2=Reserved,3=Sold,4=In repair`, `reservedOrderId`, `soldOrderId`, `stockInDate` |
| `StockInRecord` | `stock_in_record` | `stockInNo`, `phoneStockId`, imei/brand/model/color/storage/batteryHealth snapshot, `purchaseCost`, `supplier`, `orgId`, `operatorId` |
| `StockOutRecord` | `stock_out_record` | `stockOutNo`, `phoneStockId`, `imei`, `outType` `1=Sale,2=Transfer,3=Repair,4=Return`, `orderId`, `targetOrgId`, `orgId`, `operatorId` |

### Services: `PhoneStockService` only (CRUD + stats). Scheduled tasks: none.

---

## 4. Module `tikphone-integration` (`backend/tikphone-integration`)

### TikTok video → WhatsApp redirect flow (the core "TikTok Business API integration")

**There is NO inbound TikTok webhook and NO webhook signature verification.** The flow is a public **short-link redirect** (`GET /t/{videoCode}`, permitted in `SecurityConfig.java:42`), plus an OAuth callback whose CSRF protection is a Redis-stored one-time `state` (not a signature):

1. Admin creates `TikTokAuthConfig` (app_id + AES-encrypted app_secret via `tikphone.tiktok.aes-key` env `TIKPHONE_AES_KEY`) → `GET /api/v1/tiktok/auth/url?configId=` returns `https://business-api.tiktok.com/portal/auth?app_id=..&state=..&redirect_uri=..`; `state` = random UUID stored in Redis key `tikphone:tt:state:{state}` (TTL 10 min, value `{configId, orgId}`) — `TikTokAuthService.generateAuthUrl:63`.
2. TikTok calls public `GET /api/v1/tiktok/auth/callback?code&state` → state validated + deleted (one-time use), code exchanged at `https://business-api.tiktok.com/open_api/v1.3/oauth2/access_token/`, tokens stored on `tiktok_auth_config` (`authStatus=1`), access token cached in Redis `tikphone:tt:token:{configId}` (TTL `expires_in − 300s`), `advertiser_ids` normalized into `tiktok_ad_account` rows (existing soft-deleted first) — `TikTokAuthService.handleCallback:98`.
3. Video upload: `POST /api/v1/tiktok/marketing/upload-video` → TikTok `/file/video/ad/upload/` with `upload_type=UPLOAD_BY_URL`; stores `tiktokVideoId` on `TikTokVideoConfig` if `videoConfigId` given (`TikTokMarketingService.uploadVideo:48`).
4. Ad creation: `POST /api/v1/tiktok/marketing/create-ad` → gets/auto-creates `TikTokVideoConfig` (8-char UUID `videoCode`), builds landing page `={tikphone.tiktok.server-url}/t/{videoCode}` (default `http://localhost:8080`), calls TikTok `/ad/create/` with creative `{video_id, call_to_action (default "WHATSAPP"), landing_page_url, ad_format=SINGLE_VIDEO}`, saves `adId`/`landingPageUrl`/`tiktokVideoId` back to config (`TikTokMarketingService.createAd:107`).
5. End user clicks ad → `GET /t/{videoCode}?ttclid=...` (`RedirectController.redirect:29`) → `RedirectService.processClick:52`:
   - load config via Redis cache `tikphone:tt:vcache:{videoCode}` (TTL 30 min) → DB fallback;
   - if missing/disabled → 302 to `tikphone.tiktok.default-whatsapp-url` (default `https://wa.me/2348000000000`);
   - pick WhatsApp link via **weighted round-robin**: active links cached in `tikphone:tt:wlinks:{orgId}` (TTL 10 min); Redis `INCR tikphone:tt:wcounter:{orgId}`; index `counter % totalWeight` mapped over cumulative weight intervals (`WhatsAppLinkService.selectLink:141`);
   - **stores** a `tiktok_click_event` row asynchronously (`CompletableFuture.runAsync` with sync fallback): `videoCode, videoConfigId, orgId, authConfigId, adAccountId, sourceAccountId, whatsappLinkId, ip` (from `X-Forwarded-For`→`X-Real-IP`→remoteAddr), `userAgent, ttclid, referrer, redirectedTo, clickTime` (`RedirectService.recordClick:105`);
   - Redis `INCR tikphone:tt:clickcnt:{configId}` with 24h TTL;
   - returns HTTP 302 `Location: <whatsapp url>`.
6. Token resilience: `TikTokTokenProvider` (`tiktok/token/TikTokTokenProvider.java`) — Redis-first token lookup, refresh via `oauth2/refresh_token/` guarded by SETNX distributed lock `tikphone:tt:tlock:{configId}` (TTL 30s), optimistic-lock DB update, refresh-token rotation supported. `TikTokApiClient` (`tiktok/client/TikTokApiClient.java`) injects `Access-Token` header, on 401 refreshes + retries once, on 429 exponential backoff 1s/2s/4s (max 3).

### Controllers
| Controller | Base path | Endpoints |
|---|---|---|
| `RedirectController` (public) | — | `GET /t/{videoCode}` → 302 to WhatsApp; params `ttclid`, headers `Referer`, `User-Agent` |
| `TikTokAuthController` (public part) | — | `GET /api/v1/tiktok/auth/callback?code&state` (public OAuth callback, returns masked config) |
| `TikTokAuthController.Protected` | `/api/v1/tiktok/auth` | `GET /url?configId` (auth URL, `integration:tiktok:auth`); `GET /configs` (list, `integration:tiktok:view`); `POST /configs`; `PUT /configs/{id}`; `DELETE /configs/{id}`; `POST /refresh/{id}` (manual token refresh); `GET /accounts/{configId}` (ad accounts). Tokens/secrets masked to `xxxx****xxxx` |
| `TikTokVideoConfigController` | `/api/v1/tiktok/videos` | `GET` list by org; `POST` create (auto videoCode + `landingPageUrl=/t/{code}`); `PUT /{id}`; `DELETE /{id}`; `PUT /{id}/toggle` (status 1↔0). Permission `integration:tiktok:video` |
| `TikTokMarketingController` | `/api/v1/tiktok/marketing` | `POST /upload-video` (`integration:tiktok:upload`); `POST /create-ad` (`integration:tiktok:ad`) |
| `WhatsAppLinkController` | `/api/v1/whatsapp/links` | `GET` list (`integration:whatsapp:view`); `POST` create (URL unique per org, default weight=1, `integration:whatsapp:add`); `PUT /{id}` (`integration:whatsapp:edit`); `DELETE /{id}` (`integration:whatsapp:delete`); `PUT /{id}/toggle` |
| `ClickAnalyticsController` | `/api/v1/analytics/clicks` | `GET /summary`, `GET /by-video`, `GET /by-date?videoConfigId=`, `GET /by-source`, `GET /recent?page&size` — all `integration:analytics:view`, org-scoped, default range last 30 days (`ClickAnalyticsService.DEFAULT_DAYS=30`); aggregation SQL in `TikTokClickEventMapper` (`summaryStats`, `statsByVideo`, `statsByDate`, `statsBySource` → `ClickStatsVO` {clickCount, uniqueIpCount, firstClick, lastClick}, `ClickTrendVO` {clickDate, clickCount, uniqueIpCount}) |

### Entities (tables from V7__init_tiktok_integration.sql)
| Entity | `@TableName` | Key fields / enums |
|---|---|---|
| `TikTokAuthConfig` | `tiktok_auth_config` | `appId`, `appSecret` (AES hex), `accessToken`, `refreshToken`, `tokenType`, `expiresAt`, `refreshExpiresAt`, `redirectUri`, `authStatus` `0=Not authorized,1=Authorized,2=Expired,3=Failed`, `lastAuthTime`, `lastRefreshTime`, `orgId` |
| `TikTokAdAccount` | `tiktok_ad_account` | `authConfigId`, `advertiserId`, `advertiserName`, `orgId`, `status` `1=Active,0=Disabled` |
| `TikTokVideoConfig` | `tiktok_video_config` | `videoCode` (8-char UUID short code), `videoTitle`, `videoUrl`, `tiktokVideoId`, `sourceAccountId`, `sourceVideoId`, `authConfigId`, `adAccountId`, `adId`, `landingPageUrl`, `whatsappLinkId` (null=round-robin), `status` `1=active,0=disabled`, `orgId` |
| `TikTokClickEvent` | `tiktok_click_event` | append-only (no `version`): `videoCode`, `videoConfigId`, `orgId`, `authConfigId`, `adAccountId`, `sourceAccountId`, `whatsappLinkId`, `ip`, `userAgent`, `ttclid`, `referrer`, `redirectedTo`, `clickTime`, `country` |
| `WhatsAppRedirectLink` | `whatsapp_redirect_link` | `linkName`, `whatsappUrl` (e.g. `https://wa.me/234...`, unique per org), `phoneNumber`, `weight` (round-robin, default 1), `status` `1=active,0=disabled`, `orgId` |

V3__init_integration_tables.sql also creates `channel_conversation`, `channel_message`, `source_account`, `source_video` — **no Java entities/services exist for them** (WhatsApp chat sync not implemented).

### Scheduled jobs (in this module)
- **`TikTokTokenRefreshJob`** (`job/TikTokTokenRefreshJob.java`): `@Scheduled(fixedRateString="${tikphone.tiktok.token-check-interval-hours:20}000")` (note: literal property+"000" — effectively every 20,000 ms ≈ 20s by default unless property tuned; intent is 20 h), `@SchedulerLock(name="tiktokTokenRefresh", lockAtMostFor="10m")`; refreshes tokens of authorized configs expiring within `tokenRefreshBeforeExpiryHours=4`.
- **`ClickCounterFlushJob`** (`job/ClickCounterFlushJob.java`): `@Scheduled(fixedRate=5*60*1000)` (every 5 min), `@SchedulerLock(name="clickCounterFlush", lockAtMostFor="2m")`; deletes stale Redis keys `tikphone:tt:clickcnt:*` with no TTL (no DB flush — `total_clicks` column was removed).

### Config
`TikTokApiProperties` (`config/TikTokApiProperties.java`, prefix `tikphone.tiktok`): `baseUrl=https://business-api.tiktok.com/open_api/v1.3`, `authUrl`, `tokenUrl`, `refreshTokenUrl`, `callbackPath=/api/v1/tiktok/auth/callback`, `tokenRefreshBeforeExpiryHours=4`, `tokenCheckIntervalHours=20`, `defaultWhatsappUrl=https://wa.me/2348000000000`, `serverUrl=http://localhost:8080`, `aesKey` (env `TIKPHONE_AES_KEY`).

---

## 5. Requirements (需求文档.md) → Implementation matrix

| 需求 section | Status | Evidence / gaps |
|---|---|---|
| 二 客户基础资料字段 | **Implemented** | `customer` table covers all listed fields (ID/name/phone/region/source platform+account+video/first+last contact/assigned sales/status) |
| 二 客户需求字段 | **Implemented** | `customer_need` covers model/color/storage/budget/payment type/down payment/terms/trade-in |
| 三 客户等级 S/A/B/C/D/黑名单 | **Implemented (manual)** | `customerLevel` S/A/B/C/D/X via `PUT /customers/{id}/level`; no auto-scoring (Phase-3 item anyway) |
| 四 销售漏斗 10 状态 | **Implemented** | `customerStatus` 1–10 exactly matches doc; transitions manual & unvalidated; funnel chart at `GET /dashboard/funnel` (stages 1–8) |
| 五 自动跟进提醒 24h/72h/7d/15d | **Implemented (flag-only)** | `FollowUpReminderJob` escalates `reminderLevel` 1–4 on exact thresholds; triggers off `nextFollowUpTime` (any follow-up), **not specifically "报价后24小时未回复"**; no push/notification channel — surfaced via `/follow-ups/reminders`, `/follow-ups/overdue` queries |
| 六 回访记录系统 | **Implemented** | `follow_up_record` (time/content/feedback/next follow-up mandatory in schema); auto-updates customer lastContactTime |
| 七 员工管理系统（统计/排行榜） | **Partial** | Sales ranking + several KPIs via `/dashboard/sales-ranking` & `/summary`; per-employee daily stats table `employee_daily_stat` exists but is **never populated**; no 回复客户数/到店客户数 per-employee report |
| 八 客户池机制 | **Partial** | 24h-no-contact auto-reclaim implemented (`CustomerPoolReclaimJob`); 48h rule coded but redundant (same column as 24h, see job notes); **auto initial assignment & auto re-assignment to other sales NOT implemented** (manual `/assign`, `/batch-assign`; `claimFromPool` service has no endpoint) |
| 九 WhatsApp集成（自动建客户/同步聊天/回复率/管理层查看） | **Missing** | No WhatsApp Business API client; V3 tables `channel_conversation`/`channel_message`/`source_account`/`source_video` exist with zero Java code. Only outbound `wa.me` redirect links implemented (integration module) |
| 十 库存进销存 | **Implemented (per-IMEI)** | `phone_stock` IMEI/model/storage/color/battery/cost/price/status(在库/预订/售出/维修=1/2/3/4); stock-in creates units, stock-out sells/transfers/repairs; stats endpoint buggy (see §3) |
| 十一 分期管理 | **Partial** | Contract fields all present (down payment/total/terms/monthly/next payment/paid/remaining); schedule generated; **自动催款提醒 missing** (no job, only `/installments/overdue` query); `nextPaymentDate` never auto-advanced; payment rows lack due dates |
| 十二 运营数据分析 | **Partial** | TikTok account/video click analytics fully implemented (`/api/v1/analytics/clicks/*`); customer source stats `/dashboard/source-stats`; 成交率 (conversion-rate) not computed explicitly (raw funnel counts only) |
| 十三 老板数据看板 | **Mostly implemented** | `/dashboard/summary` covers 今日新增/已联系/未联系/回访/成交订单/销售额 + distributions; 今日预约到店 approximated by `customerStatus>=6` (also `/appointments/today`); 今日到店 not a separate KPI |
| 优先级第一阶段 | CRM ✅, 状态管理 ✅, 自动回访提醒 ✅(flag), 员工管理 ◐, WhatsApp同步 ❌, 老板看板 ✅ | |
| 优先级第二阶段 | 库存 ✅, 分期 ◐, 消息模板 ❌ (no message-template code anywhere), TikTok来源追踪 ✅ (short-link + ttclid + click events) | |
| 优先级第三阶段 | WhatsApp API自动化 ❌, AI客服 ❌, 自动客户评分 ❌, 自动销售分析 ❌ | Not started |

### Notable defects worth flagging in a README
- `PhoneStockService.getStats` (`PhoneStockService.java:60-69`): wrapper reuse makes `reserved`/`sold` counts always 0.
- `CustomerPoolReclaimJob` 48h rule duplicates 24h rule (both on `lastContactTime`).
- All business "No." generators (`CUS-/QT-/APT-/ORD-/INST-/SI-/SO-yyyyMMdd-NNN`) use in-memory `AtomicInteger` — duplicates after restart/multi-instance.
- `TikTokTokenRefreshJob` fixedRateString string-concatenation `"...hours:20}000"` yields 20s, not 20h, at default.
- No TikTok webhook/signature verification exists; redirect endpoint `/t/{videoCode}` relies on unguessable UUID codes; OAuth CSRF via one-time Redis state (10-min TTL).