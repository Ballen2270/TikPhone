# TikPhone

> 手机销售 CRM 客户管理 + 进销存一体化系统（面向尼日利亚市场，TikTok 获客 → WhatsApp 成交）

TikPhone 是一套全栈业务系统，核心目标是 **确保每一个 TikTok / WhatsApp 客户都被跟进、不遗漏任何潜在订单**，同时统一管理库存、销售订单、分期付款与运营数据。业务时区为 `Africa/Lagos`，货币为奈拉（₦）。

- **后端**：Java 21 / Spring Boot 3.3 多模块 Maven 工程（7 个模块），MyBatis-Plus + MySQL 8 + Redis，JWT 认证，Flyway 管理数据库版本，Knife4j 提供在线 API 文档
- **前端**：Vue 3 + TypeScript + Vite 5 + Element Plus + Pinia，Vitest 单元测试
- **集成**：TikTok Business API（OAuth 授权、视频上传、广告创建）+ 短链跳转 `/t/{code}` 按权重轮询分发到多个 WhatsApp 客服号，并记录点击事件用于投放分析

---

## 目录

- [功能模块与实现状态](#功能模块与实现状态)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [目录结构](#目录结构)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [API 文档与接口一览](#api-文档与接口一览)
- [TikTok → WhatsApp 引流链路](#tiktok--whatsapp-引流链路)
- [定时任务](#定时任务)
- [测试](#测试)
- [Roadmap](#roadmap)

---

## 功能模块与实现状态

按《需求文档.md》逐项核对的真实实现状态（截至当前代码）：

| 需求模块 | 状态 | 说明 |
|---|---|---|
| 客户基础资料 / 客户需求字段 | ✅ 已实现 | `customer` / `customer_need` 表覆盖全部字段（来源平台/账号/视频、负责销售、意向机型、预算、分期、置换等） |
| 客户等级体系（S/A/B/C/D/黑名单） | ✅ 已实现（手动） | `customerLevel` = S/A/B/C/D/X，通过接口手动调整；无自动评分（属三期需求） |
| 销售漏斗 10 状态 | ✅ 已实现 | 新客户(1)→已联系(2)→需求确认(3)→已报价(4)→分期审核中(5)→预约到店(6)→已到店(7)→已成交(8)→未成交(9)→失联(10)；状态流转为手动、无校验 |
| 自动跟进提醒（24h/72h/7d/15d） | ✅ 已实现（仅标记） | `FollowUpReminderJob` 每 30 分钟扫描，逐级升级 `reminderLevel`（1=24h…4=15d 长期跟进池）；无推送通知，通过 `/follow-ups/reminders`、`/follow-ups/overdue` 查询 |
| 回访记录系统 | ✅ 已实现 | 跟进记录含时间/内容/客户反馈/下次跟进时间，自动刷新客户最后沟通时间 |
| 员工管理 / 销售排行榜 | ◐ 部分 | 看板提供月度销售排行；`employee_daily_stat` 表已建但无代码写入（按员工的日统计未实现） |
| 客户池机制 | ◐ 部分 | 24 小时未联系自动回收入池已实现（每小时跑批）；自动分配/自动再分配未实现（仅手动 `/assign`） |
| WhatsApp 集成（自动建客户/聊天同步/回复率） | ❌ 未实现 | V3 已建 `channel_conversation` / `channel_message` / `source_account` / `source_video` 四张表，但无 Java 代码；目前仅有出站 `wa.me` 跳转链接管理 |
| 库存进销存（IMEI 序列化库存） | ✅ 已实现 | 一机一码：`phone_stock` 每行一台（IMEI 唯一），状态 在库(1)/预订(2)/售出(3)/维修(4)；入库创建机器、出库按类型变更状态，支持事务 |
| 分期管理 | ◐ 部分 | 合同 + 还款计划生成 + 还款登记已实现，还款后自动推进下一还款日并恢复逾期状态；自动催款提醒未实现 |
| 运营数据分析 | ◐ 部分 | TikTok 点击分析（按视频/日期/来源/汇总）完整；客户来源统计已有；成交率未单独计算 |
| 老板数据看板 | ✅ 已实现 | 今日新增/已联系/未联系/回访/成交订单/销售额 + 漏斗图 + 来源分布 + 销售排行 |
| TikTok 来源追踪 | ✅ 已实现 | 短链 `/t/{videoCode}` + `ttclid` + 点击事件落库 |

**前端注意**：目前仅 **登录页、老板看板、客户管理** 三个页面为完整实现；跟进/报价/预约/订单/分期/库存/入库/出库/系统管理 9 个页面为占位页（对应后端 API 大多已就绪，详见接口一览）。

---

## 技术栈

### 后端

| 组件 | 版本 | 用途 |
|---|---|---|
| Java | 21 | 语言运行时 |
| Spring Boot | 3.3.0 | 应用框架（Web / Security / Validation / Data Redis） |
| MyBatis-Plus | 3.5.7 | ORM（逻辑删除、乐观锁、分页插件） |
| MySQL | 8.x | 主数据库（utf8mb4 / InnoDB） |
| Redis (Lettuce) | — | 运行必需：登录态/Token 校验、权限缓存、TikTok token 缓存、轮询计数、分布式序列号 |
| Flyway | （随 Boot） | 数据库版本管理，启动自动建表（V1–V8） |
| jjwt | 0.12.6 | JWT 签发与校验（Access 30 分钟 / Refresh 7 天） |
| Knife4j | 4.5.0 | OpenAPI3 在线文档（`/doc.html`） |
| ShedLock | 5.13.0 | 定时任务分布式锁（JDBC，`shedlock` 表） |
| Hutool / EasyExcel / Lombok | 5.8.27 / 4.0.1 / 1.18.46 | 工具库 |

### 前端

| 组件 | 版本 | 用途 |
|---|---|---|
| Vue | 3.4 | UI 框架（`<script setup>` + Composition API） |
| TypeScript | 5.5 | 严格模式（`strict: true`），`vue-tsc` 构建前类型检查 |
| Vite | 5.3 | 开发服务器（端口 3000）与构建 |
| Element Plus | 2.7 | 组件库（unplugin 自动按需导入） |
| Pinia | 2.1 | 状态管理（setup-style stores） |
| Vue Router | 4.3 | 路由（`createWebHistory`，登录守卫） |
| Axios | 1.7 | HTTP 客户端（统一拦截器，`baseURL: /api/v1`） |
| ECharts | 5.5 | 看板图表（趋势/漏斗/来源饼图） |
| Vitest | 4.1 | 单元测试（jsdom，13 个测试文件约 2100 行） |

---

## 系统架构

```mermaid
flowchart LR
    subgraph 前端 [frontend :3000]
        UI[Vue 3 SPA<br/>Element Plus + Pinia]
    end
    subgraph 后端 [tikphone-app :8080]
        SEC[Spring Security<br/>JWT Filter]
        CRM[tikphone-crm<br/>客户/跟进/报价/预约/客户池]
        SALES[tikphone-sales<br/>订单/分期/老板看板]
        INV[tikphone-inventory<br/>库存/入库/出库]
        SYS[tikphone-system<br/>认证/用户/角色/字典]
        ITG[tikphone-integration<br/>TikTok API/短链跳转/点击分析]
        COMMON[tikphone-common<br/>R 包装/BaseEntity/Redis 工具]
    end
    MYSQL[(MySQL 8<br/>tikphone)]
    REDIS[(Redis)]
    TT[TikTok Business API]
    WA[WhatsApp wa.me]

    UI -- "/api 代理" --> SEC
    SEC --> CRM & SALES & INV & SYS & ITG
    CRM & SALES & INV & SYS & ITG --> COMMON
    后端 --> MYSQL
    后端 --> REDIS
    ITG <--> TT
    TT -- "广告落地页 /t/{code}" --> ITG
    ITG -- "302 跳转" --> WA
```

后端为**单体应用、多 Maven 模块**：业务模块（crm/sales/inventory/integration/system）打包为 jar，由 `tikphone-app` 统一装配启动（组件扫描 `com.tikphone.*`）。模块间通过 Spring Bean 直接依赖（如看板直接读 CRM 的 `CustomerMapper`）。

### Maven 模块职责

| 模块 | 职责 |
|---|---|
| `tikphone-common` | 统一返回体 `R{code,message,data}`、`PageResult`、`BaseEntity`（id/创建更新时间/创建更新人/逻辑删除 `isDeleted`/乐观锁 `version`）、错误码、业务异常、Jackson/MyBatis-Plus/Redis 配置与工具 |
| `tikphone-system` | 登录认证（BCrypt + JWT 双 token + Redis 会话）、当前用户/权限、用户/角色/字典管理 |
| `tikphone-crm` | 客户 CRUD、销售漏斗状态、客户等级、分配/批量分配、客户池回收、跟进记录与提醒查询、报价、预约 |
| `tikphone-sales` | 销售订单、分期合同与还款计划、老板数据看板（KPI/趋势/漏斗/来源/排行） |
| `tikphone-inventory` | 一机一码手机库存（IMEI）、入库单、出库单（销售/调拨/维修/退货）、库存统计 |
| `tikphone-integration` | TikTok OAuth 授权与 token 自动刷新、视频上传/广告创建、`/t/{code}` 短链 302 跳转、WhatsApp 链接加权轮询、点击事件采集与分析 |
| `tikphone-app` | 启动模块：`TikPhoneApplication`、`SecurityConfig`、`JwtAuthenticationFilter`、全局异常处理、Flyway 迁移脚本、跟进提醒/客户池回收等定时任务、ShedLock 配置 |

---

## 目录结构

```
TikPhone/
├── 需求文档.md                  # 原始业务需求（中文）
├── backend/                     # Spring Boot 多模块工程
│   ├── pom.xml                  # 父 POM（Java 21 / Boot 3.3.0 / 依赖版本管理）
│   ├── tikphone-common/         # 基础组件
│   ├── tikphone-system/         # 认证与系统管理
│   ├── tikphone-crm/            # CRM 核心
│   ├── tikphone-sales/          # 销售与看板
│   ├── tikphone-inventory/      # 进销存
│   ├── tikphone-integration/    # TikTok / WhatsApp 集成
│   └── tikphone-app/            # 启动模块
│       └── src/main/resources/
│           ├── application.yml          # 主配置（端口/JWT/TikTok）
│           ├── application-dev.yml      # dev 数据源（localhost MySQL/Redis）
│           └── db/migration/            # Flyway V1–V8
└── frontend/                    # Vue 3 SPA
    ├── vite.config.ts           # 端口 3000，/api → http://localhost:8080 代理
    ├── vitest.config.ts         # jsdom + setup mock
    └── src/
        ├── api/                 # axios 实例与接口封装（auth/customer/dashboard）
        ├── stores/              # Pinia（auth / customer）
        ├── router/              # 路由 + 登录守卫
        ├── types/               # 与后端 DTO 对应的 TS 类型、状态枚举
        ├── views/               # 12 个页面（3 个完整 + 9 个占位）
        ├── components/          # MainLayout / AppSidebar / StatusTag
        └── __tests__/           # Vitest 测试（api/stores/router/components/views）
```

---

## 快速开始

### 环境要求

| 依赖 | 版本要求 | 备注 |
|---|---|---|
| JDK | **21** | 与 `pom.xml` 一致；若本机 Maven 默认走更高版本 JDK，先 `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` |
| Maven | 3.9+ | 仓库没有 `mvnw` wrapper，需自装 |
| Node.js | 20+ | 前端 Vite 5 / Vitest 4 |
| MySQL | 8.x | 字符集 utf8mb4 |
| Redis | 6+ | 必需。登录/鉴权/缓存/序列号均依赖 Redis，不启动 Redis 无法登录 |

仓库不含 Docker/Compose/CI 配置，MySQL 与 Redis 需自行准备，例如：

```bash
docker run -d --name tikphone-mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root mysql:8.0
docker run -d --name tikphone-redis -p 6379:6379 redis:7
```

### 1. 创建数据库

```sql
CREATE DATABASE tikphone CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- 仅运行后端集成测试时需要：
CREATE DATABASE tikphone_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

表结构与种子数据由 Flyway 在应用首次启动时自动执行（`db/migration/V1`–`V8`），无需手工建表。

dev 环境默认连接 `localhost:3306/tikphone`，账号 `root/root`；Redis `localhost:6379` 无密码（见 `application-dev.yml`，可按需修改）。

### 2. 启动后端

```bash
cd backend
mvn clean install -DskipTests
mvn spring-boot:run -pl tikphone-app
# 或打包运行：
java -jar tikphone-app/target/tikphone-app-1.0.0-SNAPSHOT.jar
```

启动成功后：

| 地址 | 说明 |
|---|---|
| `http://localhost:8080` | API 根地址（业务接口前缀 `/api/v1`） |
| `http://localhost:8080/doc.html` | Knife4j 在线 API 文档（免登录） |

冒烟验证：

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}'
```

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev        # http://localhost:3000，/api 自动代理到 8080
```

### 4. 登录

| 账号 | 密码 | 角色 |
|---|---|---|
| `admin` | `admin123` | BOSS（全部菜单权限） |

种子数据另含 `BOSS / STORE_MANAGER / SALES` 三个角色定义。

其他常用命令：

```bash
# 后端
mvn test                                   # 全部测试（集成测试需要本机 MySQL tikphone_test + Redis）
mvn test -pl tikphone-common,tikphone-system,tikphone-crm,tikphone-sales,tikphone-inventory  # 仅纯单测

# 前端
npm run build          # vue-tsc 类型检查 + 产物构建（dist/）
npm run test           # vitest 单测
npm run test:coverage  # 覆盖率（v8）
```

---

## 配置说明

配置集中在 `backend/tikphone-app/src/main/resources/`。默认激活 `dev` profile（`application.yml` 中 `spring.profiles.active: dev`）；仓库没有 prod profile，部署前需自建并覆盖以下键：

| 配置键 | 默认值 | 说明 |
|---|---|---|
| `spring.datasource.url / username / password` | `localhost:3306/tikphone` / root / root | `application-dev.yml` |
| `spring.data.redis.host / port / password` | localhost / 6379 / 无 | `application-dev.yml` |
| `tikphone.jwt.secret` | 仓库内置明文字符串 | JWT HMAC 签名密钥（≥32 字符），生产必须更换并外部化 |
| `tikphone.tiktok.aes-key` | 无默认值 | TikTok `app_secret` 的 AES 加密密钥（16/24/32 字节）。不配置时保存/使用 TikTok 授权会报错。环境变量名为 `TIKPHONE_TIKTOK_AESKEY` |
| `tikphone.tiktok.server-url` | `http://localhost:8080` | 对外公网地址，用于生成广告落地页 `/t/{code}`，投放前必须改为公网域名 |
| `tikphone.tiktok.default-whatsapp-url` | `https://wa.me/2348000000000` | 视频配置缺失/停用时的兜底跳转 |
| `tikphone.tiktok.base-url` 等 | TikTok Business API v1.3 官方地址 | 一般无需修改 |

TikTok 的 `app_id / app_secret` 不在配置文件中，通过 `/api/v1/tiktok/auth/configs` 接口录入，secret 用上述 AES 密钥加密后存 `tiktok_auth_config` 表。

认证模型：登录返回 `accessToken`（30 分钟）+ `refreshToken`（7 天），Redis 同步存储会话；请求头 `Authorization: Bearer <accessToken>`；接口级权限通过 `@PreAuthorize("hasAuthority('crm:customer:view')")` 控制（权限码由角色-菜单种子数据下发）。

---

## API 文档与接口一览

完整接口说明见运行后的 Knife4j：`http://localhost:8080/doc.html`。主要接口分组：

| 分组 | 基础路径 | 关键端点 |
|---|---|---|
| 认证 | `/api/v1/auth` | `POST /login`、`POST /logout`、`GET /current-user`、`POST /refresh` |
| 客户 | `/api/v1/customers` | 分页列表（keyword/status/level/inPool 等过滤）、CRUD、`PUT /{id}/status`（漏斗流转）、`PUT /{id}/level`、`PUT /{id}/assign`、`POST /batch-assign`、`GET /pool`（客户池）、`POST /{id}/reclaim`、`GET|PUT /{id}/needs` |
| 跟进 | `/api/v1/follow-ups` | 列表、新增（自动刷新客户最后沟通时间）、`GET /reminders`（今日提醒）、`GET /overdue`（逾期） |
| 报价 / 预约 | `/api/v1/quotations`、`/api/v1/appointments` | 列表、新增、状态变更、`GET /appointments/today` |
| 订单 | `/api/v1/orders` | 列表、新增（`ORD-yyyyMMdd-NNN`）、状态变更 |
| 分期 | `/api/v1/installments` | 合同 CRUD、`GET|POST /{id}/payments`（还款计划/登记）、`GET /overdue` |
| 库存 | `/api/v1/phone-stock`、`/api/v1/stock-in`、`/api/v1/stock-out` | 库存列表、`GET /imei/{imei}`、入库（创建库存行）、出库（销售/调拨/维修/退货）、`GET /stats` |
| 老板看板 | `/api/v1/dashboard` | `GET /summary`（今日 KPI + 分布）、`GET /trends?days=`、`GET /sales-ranking`、`GET /source-stats`、`GET /funnel` |
| 系统 | `/api/v1/users`、`/api/v1/dicts` | 用户管理（重置密码、离职转移）、字典 |
| TikTok 集成 | `/api/v1/tiktok/*`、`/api/v1/whatsapp/links`、`/api/v1/analytics/clicks` | 授权配置/OAuth 回调、视频配置、上传视频/创建广告、WhatsApp 链接管理、点击分析 |
| 公开跳转 | `/t/{videoCode}` | 免登录，302 跳转到 WhatsApp |

约定：统一返回 `{code, message, data}`，`code === 200` 为成功；分页返回 `{records, total, current, size}`；分页参数为 `page` / `size`。

> 前端目前只消费 认证 / 客户 / 跟进新增 / 看板 四组接口，其余约 50 个端点等待对应页面开发（9 个占位页）。

---

## TikTok → WhatsApp 引流链路

集成模块实现了「视频广告 → 私域 WhatsApp」的完整闭环（无入站 webhook，采用短链跳转方案）：

1. **授权**：录入 TikTok 开发者应用（app_id/secret）→ `GET /api/v1/tiktok/auth/url` 生成授权链接（CSRF `state` 存 Redis，10 分钟一次性）→ TikTok 回调 `GET /api/v1/tiktok/auth/callback` 换取 access/refresh token，广告主账户列表落库。
2. **投放**：`POST /tiktok/marketing/upload-video`（URL 方式上传视频）→ `POST /tiktok/marketing/create-ad` 创建广告，落地页自动生成为 `{server-url}/t/{videoCode}`（8 位短码），CTA 默认 `WHATSAPP`。
3. **跳转**：用户点击广告 → `GET /t/{videoCode}?ttclid=...` → 按**权重轮询**（Redis `INCR` 计数 + 权重区间）选择一个启用中的 WhatsApp 链接 → 302 跳转，同时异步记录点击事件（IP/UA/ttclid/referrer/跳转目标）。
4. **分析**：`/api/v1/analytics/clicks/*` 提供汇总、按视频、按日期、按来源的点击统计（默认最近 30 天）。
5. **token 维护**：`TikTokTokenRefreshJob` 每 20 小时检查一次，在过期前 4 小时自动刷新（SETNX 分布式锁防并发），API 客户端遇 401 自动刷新重试、429 指数退避。

---

## 定时任务

均通过 ShedLock（`shedlock` 表）保证多实例只跑一份：

| 任务 | 频率 | 作用 |
|---|---|---|
| `FollowUpReminderJob` | 每 30 分钟 | 按 24h/72h/7d/15d 逐级升级客户 `reminderLevel`（重点回访/长期跟进池标记） |
| `CustomerPoolReclaimJob` | 每小时 | 已分配但超过 24h 未联系的客户自动回收进客户池 |
| `TikTokTokenRefreshJob` | 每 20 小时 | 刷新临期 TikTok access token |
| `ClickCounterFlushJob` | 每 5 分钟 | 清理无 TTL 的 Redis 点击计数键 |

---

## 测试

| 位置 | 类型 | 运行条件 |
|---|---|---|
| `backend/*/src/test`（common/system/crm/sales/inventory） | 纯单元测试（JUnit5 + Mockito） | 无外部依赖 |
| `backend/tikphone-app/src/test` | Spring 集成测试（`@SpringBootTest` + `@ActiveProfiles("test")`） | 需本机 MySQL `tikphone_test` + Redis |
| `frontend/src/__tests__`（13 个文件，约 2100 行） | Vitest + Vue Test Utils（jsdom，Element Plus 全量 stub） | 无外部依赖，`npm run test` |

---

## Roadmap

- **一期收尾**：实现客户池自动分配/再分配；员工日统计落库（`employee_daily_stat`）
- **二期**：9 个占位页面对接既有后端 API（跟进/报价/预约/订单/分期/库存/出入库/系统管理）；分期自动催款任务；消息模板
- **三期**：WhatsApp Business API（自动建客户、聊天同步、回复率统计）；AI 客服；客户自动评分；自动销售分析

## License

见仓库根目录 [LICENSE](LICENSE)。
