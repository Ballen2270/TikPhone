# TikPhone RUNBOOK (verified by source inspection, 2026-06-12)

Repo: `/Users/yanjoy/codeWorkSpace/vscode/TikPhone` — monorepo: `backend/` (Maven multi-module, Spring Boot 3.3.0) + `frontend/` (Vue 3 + Vite 5). No README content (`README.md` is one line: `# TikPhone`).

## 1. Prerequisites

| Component | Required version | Source of truth |
|---|---|---|
| JDK | **21** (`java.version=21`, compiler source/target 21) | `backend/pom.xml:31-33` |
| Maven | **System Maven required — NO `mvnw`/`.mvn` wrapper exists anywhere in repo** | verified by `find` |
| Node.js | No `engines` field, no `.nvmrc`. Vite 5 + Vitest 4 + jsdom 29 ⇒ Node ≥ 20 recommended | `frontend/package.json` |
| MySQL | **MySQL 8.x** (driver `com.mysql.cj.jdbc.Driver`, `mysql-connector-j` runtime dep, `flyway-mysql`, InnoDB/utf8mb4 DDL) | `application-dev.yml:7`, `tikphone-app/pom.xml:41-55` |
| Redis | **Required at runtime** (Lettuce via `spring-boot-starter-data-redis` in `tikphone-common/pom.xml:39`). Login, logout, token validation, and permission lookup all hit Redis (`AuthService.java:81-82`, `JwtAuthenticationFilter.java:43,61`). App login will fail without it. | `application-dev.yml:13-19` |

Machine state observed: `java 21.0.11` on PATH; Maven 3.9.14 but **its JAVA_HOME resolves to Homebrew OpenJDK 25.0.2** — set `JAVA_HOME` to a JDK 21 before building to match the pom; Node v25.8.1; `mysql` and `redis-server` CLIs **not installed** on this machine (must be provided, e.g. via Homebrew or Docker — no compose file is provided in repo).

Spring Boot: 3.3.0. Key libs: MyBatis-Plus 3.5.7, jjwt 0.12.6, Knife4j 4.5.0, ShedLock 5.13.0, Hutool 5.8.27, EasyExcel 4.0.1, Lombok 1.18.46. (Aliyun OSS 3.17.4 is declared as a version property only — **no module actually depends on OSS; no OSS keys needed**.)

## 2. Database setup

- Dev DB name: **`tikphone`**; user `root` / password `root` (`backend/tikphone-app/src/main/resources/application-dev.yml:4-6`). JDBC URL: `jdbc:mysql://localhost:3306/tikphone?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Africa/Lagos&allowPublicKeyRetrieval=true`
- Test DB name: **`tikphone_test`**, same root/root (`backend/tikphone-app/src/test/resources/application-test.yml:6-8`). Required only for `tikphone-app` integration tests.
- Flyway: enabled, `baseline-on-migrate: true`, migrations at `classpath:db/migration` (`application.yml:20-23`). **Flyway creates all tables and seed data automatically on first boot, but does NOT create the database itself** (`V1__init_sys_tables.sql:5`: "Database is selected via JDBC URL; no CREATE DATABASE / USE needed").
- Migrations V1–V7; all tables `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`. Tables: `sys_org,sys_user,sys_role,sys_user_role,sys_menu,sys_role_menu,sys_dict,sys_login_log,sys_audit_log,shedlock` (V1); `customer,customer_need,customer_assignment_log,follow_up_record,follow_up_reminder,quotation,appointment,message_template` (V2); `channel_conversation,channel_message,source_account,source_video` (V3); `sales_order,installment_contract,installment_payment,employee_daily_stat` (V4); `phone_stock,stock_in_record,stock_out_record` (V5); seed data (V6); `tiktok_auth_config,tiktok_ad_account,tiktok_video_config,tiktok_click_event,whatsapp_redirect_link` (V7).

```sql
CREATE DATABASE tikphone CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE tikphone_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;  -- only for backend integration tests
```

Redis dev config: `localhost:6379`, **no password**, database 0 (`application-dev.yml:13-19`).

## 3. Backend commands

All from `backend/` (system `mvn`; no wrapper):

```bash
# Build (skip tests)
cd /Users/yanjoy/codeWorkSpace/vscode/TikPhone/backend
mvn clean install -DskipTests

# Run the app (entry module tikphone-app, main class com.tikphone.TikPhoneApplication)
mvn spring-boot:run -pl tikphone-app
# or after packaging:
java -jar tikphone-app/target/tikphone-app-1.0.0-SNAPSHOT.jar

# Run all tests (unit tests in modules + Spring integration tests in tikphone-app)
mvn test
# Unit tests only (pure Mockito, no DB/Redis needed):
mvn test -pl tikphone-common,tikphone-system,tikphone-crm,tikphone-sales,tikphone-inventory
# Integration tests (NEED MySQL tikphone_test + Redis running; @SpringBootTest @ActiveProfiles("test")):
mvn test -pl tikphone-app
```

Profiles: only `application.yml` (sets `spring.profiles.active: dev`) and `application-dev.yml` exist in main resources; `application-test.yml` exists in test resources (activated by `@ActiveProfiles("test")` in `BaseControllerTest.java`). There is **no prod profile** — create one for deployment. Override profile with `--spring.profiles.active=...` or `SPRING_PROFILES_ACTIVE`.

Config keys a user must know/override (all under `tikphone-app/src/main/resources/application.yml` unless noted):

| Key | Default | Notes |
|---|---|---|
| `spring.datasource.url/username/password` | localhost/root/root | `application-dev.yml:4-6` |
| `spring.data.redis.host/port/password/database` | localhost/6379/(none)/0 | `application-dev.yml:13-18` |
| `tikphone.jwt.secret` | `TikPhoneSecretKeyFor2026MustBeAtLeast32CharsLong!!` | hardcoded in `application.yml:53`; consumed by `JwtConfig.java:14` (`@Value("${tikphone.jwt.secret}")`); must be ≥32 chars (HMAC-SHA). Override in prod. |
| `tikphone.tiktok.aes-key` | **UNSET — no default** | `TikTokApiProperties.java:65`. AES key (16/24/32 bytes) used to encrypt/decrypt TikTok `app_secret` (`TikTokAuthService.java:335-345`, `TikTokTokenProvider.java:283`). Javadoc claims env var `TIKPHONE_AES_KEY`, but nothing reads that name — the correct override via Spring relaxed binding is env `TIKPHONE_TIKTOK_AESKEY` or property `tikphone.tiktok.aes-key`. Without it, saving/using TikTok credentials NPEs. |
| `tikphone.tiktok.server-url` | `http://localhost:8080` | code default only (`TikTokApiProperties.java:60`); public URL used in ad landing pages |
| `tikphone.tiktok.base-url/auth-url/token-url/refresh-token-url/callback-path/default-whatsapp-url` | TikTok business-api URLs / `/api/v1/tiktok/auth/callback` / `https://wa.me/2348000000000` | `application.yml:55-63` |
| TikTok app_id / app_secret | — | **NOT in config**; stored in DB table `tiktok_auth_config` (V7), entered at runtime via API, secret AES-encrypted |
| WhatsApp | — | no API credentials needed; only redirect links in `whatsapp_redirect_link` table + fallback `tikphone.tiktok.default-whatsapp-url` |

Server: port **8080**, context-path **/** (`application.yml:1-4`). Timezone Africa/Lagos. CORS already allows all origins on `/api/**` (`WebMvcConfig.java:14-20`).

## 4. Frontend commands

From `frontend/`:

```bash
cd /Users/yanjoy/codeWorkSpace/vscode/TikPhone/frontend
npm install          # package-lock.json present (npm)
npm run dev          # vite dev server → http://localhost:3000
npm run build        # vue-tsc && vite build → dist/
npm run preview      # preview built dist
npm run test         # vitest run (jsdom, setup: src/test/setup.ts)
npm run test:watch   # vitest watch
npm run test:coverage  # vitest run --coverage (v8 provider; text/json/html reporters)
```

- Dev server: port **3000**; proxies `/api` → `http://localhost:8080` (`vite.config.ts:26-33`), so **backend must be running on 8080** for the UI to work. Axios `baseURL: '/api/v1'` (`src/api/index.ts:6`); JWT stored in `localStorage.access_token`.
- No `.env*` files; no `VITE_*` variables used.
- Frontend tests are self-contained (Element Plus and storage mocked in `src/test/setup.ts`); no backend needed.

## 5. URLs after startup

| What | URL |
|---|---|
| Backend base | `http://localhost:8080` (API prefix `/api/v1/...`) |
| Knife4j UI | `http://localhost:8080/doc.html` (publicly whitelisted, `SecurityConfig.java:38`; also `/v3/api-docs`) |
| Health endpoint | **None** — Spring Boot Actuator is not a dependency. Closest probe: `POST /api/v1/auth/login` |
| Public (no-JWT) endpoints | `/api/v1/auth/**`, `/doc.html`, `/webjars/**`, `/v3/api-docs/**`, `/swagger-resources/**`, `/t/**` (short-link redirect), `/api/v1/tiktok/auth/callback` (`SecurityConfig.java:36-44`) |
| Frontend | `http://localhost:3000` (login page at `/login`) |
| Default login | **`admin` / `admin123`** (BCrypt hash seeded in `V6__init_seed_data.sql:12-13`, role BOSS with all menus). Roles seeded: BOSS, STORE_MANAGER, SALES |

Login smoke test:
```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{"username":"admin","password":"admin123"}'
```

## 6. Docker / Compose / CI

**None.** No `Dockerfile`, no `docker-compose*`, no `.github/` directory, no Makefile, no shell scripts (verified by find at root, `backend/`, `frontend/`). `.trellis/scripts/` contains only Trellis workflow tooling (Python), unrelated to running the app. You must provision MySQL 8 + Redis yourself, e.g.:
```bash
docker run -d --name tikphone-mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root mysql:8.0
docker run -d --name tikphone-redis -p 6379:6379 redis:7
```

## 7. Broken / risky items (honest flags)

1. **No Maven wrapper** (`mvnw` absent) — fresh clones need a preinstalled Maven; pin 3.9.x.
2. **Maven on this machine runs under JDK 25** (Homebrew default), while pom targets 21 and `java` on PATH is 21.0.11. Set `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` before `mvn` to avoid Lombok/javac surprises.
3. **`application-test.yml:18` sets Redis password `AIzaSyCxgkOuuhEqLgzeUeqETl`** (looks like an accidentally pasted Google API key). Against a default no-auth local Redis, Lettuce sends `AUTH` and the connection fails — `mvn test -pl tikphone-app` integration tests will not pass with a stock Redis unless this password is removed from the file or `requirepass` is set to match. Also a leaked-credential hygiene issue.
4. **Integration tests require live localhost MySQL (`tikphone_test`) + Redis** — no Testcontainers/H2; CI without those services will fail. `flyway.clean-disabled: false` in test config means the test DB can be wiped.
5. **`tikphone.tiktok.aes-key` has no default and no entry in any yml**; the Javadoc names a non-existent env var `TIKPHONE_AES_KEY` (`TikTokApiProperties.java:63`). TikTok credential save/refresh will NPE until you set `tikphone.tiktok.aes-key` (env: `TIKPHONE_TIKTOK_AESKEY`) to a 16/24/32-byte key.
6. **JWT secret and DB root/root credentials are committed in plaintext** (`application.yml:53`, `application-dev.yml:5-6`) and there is no prod profile — must be externalized before any deployment.
7. `TikTokTokenRefreshJob.java:34` uses `fixedRateString = "${tikphone.tiktok.token-check-interval-hours:20}000"` — string concatenation makes the rate `20000` ms (20 seconds), not 20 hours; the token check job runs ~3600x more often than documented.
8. Default profile is hardwired to `dev` (`application.yml:10`), so a bare `java -jar` always expects localhost MySQL/Redis.
9. No actuator/health endpoint and no liveness probe target.
10. Frontend `npm run build` runs `vue-tsc` strict type-check first — type errors block the build.
11. Working tree has uncommitted changes (poms, JwtAuthenticationFilter, migrations V1/V6, CustomerController, AuthService, frontend package.json + all test suites are untracked) — the runbook above reflects the working tree, not HEAD (`git log -5`: HEAD = `3731bca`).