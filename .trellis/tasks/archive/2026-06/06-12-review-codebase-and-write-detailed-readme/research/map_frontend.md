# TikPhone Frontend Map (`/Users/yanjoy/codeWorkSpace/vscode/TikPhone/frontend`)

Stack: Vue 3.4 + TypeScript 5.5 + Vite 5 + Element Plus 2.7 + Pinia 2.1 + Vue Router 4.3 + Axios 1.7 + ECharts 5.5 + dayjs + sass. Entry HTML: `index.html` (`lang="zh-CN"`, title `TikPhone CRM`, mounts `#app`, loads `/src/main.ts`).

## 1. Build / Tooling

### `vite.config.ts`
- Plugins: `@vitejs/plugin-vue`; `unplugin-auto-import/vite` (`AutoImport`) with `ElementPlusResolver`, `imports: ['vue', 'vue-router', 'pinia']`, dts → `src/auto-imports.d.ts`; `unplugin-vue-components/vite` (`Components`) with `ElementPlusResolver`, dts → `src/components.d.ts`.
- Alias: `'@' → resolve(__dirname, 'src')`.
- Dev server: **port 3000**; proxy: `'/api' → http://localhost:8080`, `changeOrigin: true`, **no rewrite** (path `/api/...` passed through as-is to backend).

### `tsconfig.json`
- target ES2020, module ESNext, moduleResolution `bundler`, `strict: true`, `noEmit`, `jsx: preserve`, `allowImportingTsExtensions`, `noUnusedLocals/Parameters: false`, `noFallthroughCasesInSwitch: true`.
- `baseUrl: "."`, paths `"@/*": ["src/*"]`. Includes `src/**/*.{ts,tsx,vue,d.ts}`. References `tsconfig.node.json` (composite, includes only `vite.config.ts`).

### `vitest.config.ts`
- Plugins: vue only; alias `'@' → src`.
- `test`: `globals: true`, `environment: 'jsdom'`, `setupFiles: ['./src/test/setup.ts']`, `include: ['src/**/*.{test,spec}.{ts,tsx}']`, coverage provider `v8`, reporters `['text','json','html']`.

### `package.json` (name `tikphone-frontend`, version 1.0.0, `"type": "module"`)
Scripts:
- `dev`: `vite`
- `build`: `vue-tsc && vite build`
- `preview`: `vite preview`
- `test`: `vitest run`
- `test:watch`: `vitest`
- `test:coverage`: `vitest run --coverage`

Deps: `@element-plus/icons-vue ^2.3.1`, `axios ^1.7.2`, `dayjs ^1.11.11`, `echarts ^5.5.0`, `element-plus ^2.7.6`, `pinia ^2.1.7`, `vue ^3.4.29`, `vue-router ^4.3.3`. DevDeps: `@pinia/testing ^0.1.3`, `@types/node ^20.14.9`, `@vitejs/plugin-vue ^5.0.5`, `@vue/test-utils ^2.4.11`, `happy-dom ^20.10.2`, `jsdom ^29.1.1`, `sass ^1.77.6`, `typescript ^5.5.2`, `unplugin-auto-import ^0.17.6`, `unplugin-vue-components ^0.27.2`, `vite ^5.3.1`, `vitest ^4.1.8`, `vue-tsc ^2.0.21`.

### `src/env.d.ts`
Declares `*.vue` module; `ImportMetaEnv.VITE_API_BASE_URL: string` (declared but **not used anywhere** — axios baseURL is hardcoded).

## 2. `src/main.ts` Bootstrapping
1. `createApp(App)` from `App.vue` (which is just `<router-view />` + `#app { width:100%; height:100vh }`).
2. Imports `element-plus/dist/index.css` and `./assets/styles/global.scss` (CSS reset, Inter/Segoe UI font, bg `#f0f2f5`, Element Plus overrides: `.el-button` radius 8px, `.el-card` 12px, `.el-dialog` 16px, 6px webkit scrollbar).
3. Registers **all** Element Plus icons globally via `for (const [key, component] of Object.entries(ElementPlusIconsVue)) app.component(key, component)`.
4. `app.use(createPinia())`, `app.use(router)`, `app.use(ElementPlus, { size: 'default' })`, `app.mount('#app')`.

## 3. Router — `src/router/index.ts`
`createRouter({ history: createWebHistory(), routes })`. All components lazy-loaded via dynamic `import()`.

| Path | Name | Component | Meta |
|---|---|---|---|
| `/login` | `Login` | `@/views/login/LoginView.vue` | `{ public: true }` |
| `/` | (none) | `@/components/layout/MainLayout.vue` | `redirect: '/customers'` |
| `/dashboard` (child) | `Dashboard` | `@/views/dashboard/DashboardView.vue` | `title: '老板看板', icon: 'Monitor', permission: 'dashboard:view'` |
| `/customers` | `Customers` | `@/views/customer/CustomerView.vue` | `title: '客户管理', icon: 'User', permission: 'crm:customer:view'` |
| `/follow-ups` | `FollowUps` | `@/views/followUp/FollowUpView.vue` | `title: '跟进记录', icon: 'Edit', permission: 'crm:followup:view'` |
| `/quotations` | `Quotations` | `@/views/quotation/QuotationView.vue` | `title: '报价管理', icon: 'Money', permission: 'crm:quotation:view'` |
| `/appointments` | `Appointments` | `@/views/appointment/AppointmentView.vue` | `title: '预约管理', icon: 'Calendar', permission: 'crm:appointment:view'` |
| `/orders` | `Orders` | `@/views/order/OrderView.vue` | `title: '销售订单', icon: 'List', permission: 'sales:order:view'` |
| `/inventory` | `Inventory` | `@/views/inventory/InventoryView.vue` | `title: '手机库存', icon: 'Iphone', permission: 'inventory:stock:view'` |
| `/stock-in` | `StockIn` | `@/views/stockIn/StockInView.vue` | `title: '入库管理', icon: 'Download', permission: 'inventory:stockin:view'` |
| `/stock-out` | `StockOut` | `@/views/stockOut/StockOutView.vue` | `title: '出库管理', icon: 'Upload', permission: 'inventory:stockout:view'` |
| `/installments` | `Installments` | `@/views/installment/InstallmentView.vue` | `title: '分期管理', icon: 'CreditCard', permission: 'sales:installment:view'` |
| `/system` | `System` | `@/views/system/SystemView.vue` | `title: '系统管理', icon: 'Setting', permission: 'system:manage'` |

**Guard** (`router.beforeEach`, index.ts:91-107):
1. `to.meta.public` → `next()` immediately.
2. `localStorage.getItem('access_token')` missing → `next('/login')`.
3. If `to.meta.permission` set: parse `JSON.parse(localStorage.getItem('permissions') || '[]')`; if it contains the required permission **or** contains `'dashboard:view'` (boss bypass) → `next()`.
4. **Fall-through `next()` at the end — i.e., even a user lacking the permission is ultimately allowed through** (the permission check is effectively advisory). No dynamic route registration, no title-setting afterEach, no redirect query param.

## 4. Pinia Stores (setup-style stores)

### `src/stores/auth.ts` — `useAuthStore` (id `'auth'`)
State (refs): `token` (init from `localStorage.getItem('access_token')`), `refreshToken` (init from `localStorage.getItem('refresh_token')`), `user: CurrentUserVO | null`, `permissions: string[]`.
Computed: `isLoggedIn` (`!!token`), `isBoss` (`user.roleCodes.includes('BOSS')`).
Actions:
- `login(username, password)` → `POST /auth/login`; sets token/refreshToken/user/permissions; persists **localStorage keys: `access_token`, `refresh_token`, `permissions` (JSON-stringified array)**; returns `LoginVO`.
- `fetchCurrentUser()` → `GET /auth/current-user`; updates `user`/`permissions` + `permissions` key in localStorage; on error calls `clearAuth()`.
- `doLogout()` → calls logout API, `finally clearAuth()`.
- `clearAuth()` → resets all refs, removes all 3 localStorage keys.
- `hasPermission(p)` → `permissions.includes(p) || isBoss`.

### `src/stores/customer.ts` — `useCustomerStore` (id `'customer'`)
State: `list: Customer[]`, `current: Customer | null`, `total: 0`, `loading: false`, `filters: { page: 1, size: 20, keyword: '', status?, level?, sourcePlatform?, inPool? }`.
Actions: `fetchList()` (builds params from filters, sets `list`/`total` from `PageResult`, loading toggling), `fetchDetail(id)`, `create(data)` (then refetch list), `update(id, data)` (refetch detail if current matches), `remove(id)` (clear current if matching, refetch list), `changeStatus(id, status)`, `changeLevel(id, level)`, `assign(id, userId)`, `saveNeeds(id, need)` (each refetch detail if current matches), `selectCustomer(customer | null)`.

## 5. API Layer

### Axios instance — `src/api/index.ts` (note: this is the request module; there is **no `src/utils/request.ts`**)
- `axios.create({ baseURL: '/api/v1', timeout: 15000, headers: { 'Content-Type': 'application/json' } })`.
- Request interceptor: reads `localStorage.getItem('access_token')`; sets header `Authorization: Bearer <token>`.
- Response interceptor (success): unwraps `response.data`; if `res.code === 200` returns `res.data` (so API functions resolve to payload directly); otherwise `ElMessage.error(res.message || 'Request failed')` + reject.
- Response interceptor (error): `401` → remove `access_token` + `refresh_token` from localStorage, `router.push('/login')`, `ElMessage.error('登录已过期，请重新登录')`; `403` → `ElMessage.error('没有权限执行此操作')`; else → `ElMessage.error(error.response?.data?.message || '网络错误')`; always rejects.

### `src/api/auth.ts`
| Function | Method + Path |
|---|---|
| `login(username, password): Promise<LoginVO>` | `POST /auth/login` (body `{username, password}`) |
| `logout(): Promise<void>` | `POST /auth/logout` |
| `getCurrentUser(): Promise<CurrentUserVO>` | `GET /auth/current-user` |
| `refreshToken(): Promise<LoginVO>` | `POST /auth/refresh` |

### `src/api/customer.ts`
| Function | Method + Path |
|---|---|
| `getCustomers(params): Promise<PageResult<Customer>>` | `GET /customers` (query params) |
| `getCustomer(id): Promise<Customer>` | `GET /customers/{id}` |
| `createCustomer(data): Promise<Customer>` | `POST /customers` |
| `updateCustomer(id, data): Promise<Customer>` | `PUT /customers/{id}` |
| `deleteCustomer(id): Promise<void>` | `DELETE /customers/{id}` |
| `updateCustomerStatus(id, status): Promise<void>` | `PUT /customers/{id}/status?status=` (null body) |
| `updateCustomerLevel(id, level): Promise<void>` | `PUT /customers/{id}/level?level=` (null body) |
| `assignCustomer(id, userId): Promise<void>` | `PUT /customers/{id}/assign?userId=` (null body) |
| `getCustomerPool(params): Promise<PageResult<Customer>>` | `GET /customers/pool` |
| `reclaimCustomer(id): Promise<void>` | `POST /customers/{id}/reclaim` |
| `getCustomerNeeds(id): Promise<CustomerNeed>` | `GET /customers/{id}/needs` |
| `upsertCustomerNeeds(id, data): Promise<CustomerNeed>` | `PUT /customers/{id}/needs` |

### `src/api/dashboard.ts`
| Function | Method + Path |
|---|---|
| `getDashboardSummary(): Promise<any>` | `GET /dashboard/summary` |
| `getDashboardTrends(days = 7): Promise<any[]>` | `GET /dashboard/trends?days=` |
| `getSalesRanking(limit = 10): Promise<any[]>` | `GET /dashboard/sales-ranking?limit=` |
| `getSourceStats(): Promise<any>` | `GET /dashboard/source-stats` |
| `getFunnel(): Promise<any[]>` | `GET /dashboard/funnel` |

(Full effective URLs are `/api/v1/<path>` via baseURL; one inline ad-hoc call exists in CustomerView.vue:303 — `request.post('/follow-ups', { customerId, followUpType, content, customerFeedback, nextFollowUpTime })`.)

## 6. Views & Components

### Views (`src/views/`)
- `login/LoginView.vue` — Login card (username/password el-form with required rules, show-password, enter-to-submit); calls `authStore.login`, on success `ElMessage.success('登录成功')` + `router.push('/')`; gradient navy background.
- `dashboard/DashboardView.vue` — "老板看板": 8 KPI cards (今日新增客户/已联系/未联系/回访客户/预约到店/到店/成交订单/销售额 in ₦); ECharts trend (bar+line dual y-axis, 7 days), funnel chart, source pie chart; sales ranking el-table (userId/orderCount/salesAmount); `Promise.all` of all 5 dashboard endpoints on mount; resize listener + chart dispose on unmount.
- `customer/CustomerView.vue` — Two-panel CRM workspace (380px list + detail): search input (keyword → fetchList), 7 status filter tabs (全部/新线索1/初步沟通2/需求确认3/报价中4/已成交8/流失10), avatar customer cards with `StatusTag`, pagination; detail panel with header actions (编辑/添加跟进/更多 dropdown: 变更状态·变更等级·分配销售 — all three plus 编辑 are TODO stubs), tabs 基本信息 + 需求信息 (el-descriptions); "新增客户" dialog (name/phone required, region, sourcePlatform select tiktok/whatsapp/referral/walk_in, sourceAccount, remark); "添加跟进记录" dialog (followUpType 1电话/2WhatsApp/3到店/4上门, content required, customerFeedback, nextFollowUpTime date-picker) posting to `/follow-ups`.
- `followUp/FollowUpView.vue`, `appointment/AppointmentView.vue`, `quotation/QuotationView.vue`, `order/OrderView.vue`, `installment/InstallmentView.vue`, `stockIn/StockInView.vue`, `stockOut/StockOutView.vue`, `inventory/InventoryView.vue`, `system/SystemView.vue` — **all 9 are identical placeholders**: page title = component name + `<el-empty description="模块开发中..." />`. No script logic.

### Components
- `components/layout/MainLayout.vue` — flex shell: `<AppSidebar /> + <router-view />` in `.main-content`; `onMounted`: if `isLoggedIn && !user` → `authStore.fetchCurrentUser()`.
- `components/layout/AppSidebar.vue` — 64px-wide dark gradient icon rail; hardcoded `navItems` array of 11 routes (same titles/icons as router meta, **not permission-filtered**); active state by exact `route.path` match; bottom logout button with `ElMessageBox.confirm('确定要退出登录吗？')` → `authStore.doLogout()` → `router.push('/login')`.
- `components/common/StatusTag.vue` — pill tag; props `{ status: number }`; maps via `CustomerStatusLabel`/`CustomerStatusColor` from `@/types`; fallback `未知` / `{bg:'#F3F4F6', text:'#6B7280'}`.
- **No `src/composables/` directory exists.** No customer-specific component dir (`components/customer/` does not exist). Generated dts: `src/auto-imports.d.ts`, `src/components.d.ts`.

## 7. Types — `src/types/index.ts`
- `ApiResult<T>` `{ code, message, data }`; `PageResult<T>` `{ records, total, current, size }`; `PageQuery` `{ page, size, keyword?, [k: string]: any }`.
- `enum CustomerStatus` 1–10: NEW=1, CONTACTED=2, NEED_CONFIRMED=3, QUOTED=4, INSTALLMENT_REVIEW=5, APPOINTMENT=6, VISITED=7, CLOSED=8, NOT_CLOSED=9, LOST=10; `CustomerStatusLabel` (Chinese labels 新客户…失联) and `CustomerStatusColor` (bg/text hex per status).
- `CustomerLevel = 'S'|'A'|'B'|'C'|'D'|'X'` + `CustomerLevelLabel` (S级-今天成交 … 黑名单).
- Interfaces: `Customer` (id, customerNo, customerName, phone, region, avatarColor, sourcePlatform, sourceAccount, sourceVideo, assignedUserId, assignedUserName?, orgId, customerStatus, customerLevel, firstContactTime, lastContactTime, nextFollowUpTime, reminderLevel, isInPool, reclaimCount, remark, need?), `CustomerNeed` (intendedModel/Brand, color, storage, budgetMin/Max, paymentType, downPayment, installmentTerms, hasTradeIn, tradeInModel, tradeInValue), `FollowUpRecord`, `Quotation`, `Appointment`, `LoginVO` (accessToken, refreshToken, expiresIn, user), `CurrentUserVO` (id, username, realName, phone, email, avatar, orgId, orgName, roleCodes[], permissions[]).

## 8. Tests

### Setup — `src/test/setup.ts`
- Replaces jsdom localStorage with `InMemoryLocalStorage` class via `vi.stubGlobal` (vitest v4 workaround).
- `vi.mock('element-plus')` keeping actual exports but stubbing `ElMessage` (success/error/warning/info) and `ElMessageBox` (confirm/alert) with `vi.fn()`.
- `config.global.stubs` for ~28 `el-*` components + RouterLink/RouterView.

### `src/__tests__/` layout (13 files, 2098 lines total)
- `api/auth.test.ts` (70) — verifies 4 auth endpoints' method+path.
- `api/customer.test.ts` (161) — verifies all 12 customer endpoints.
- `api/dashboard.test.ts` (95) — verifies 5 dashboard endpoints incl. default params.
- `api/index.test.ts` (182) — interceptors: Bearer attach, no-token case, code-200 unwrap, business-error reject, 401 token-clear+redirect, 403, network errors.
- `components/AppSidebar.test.ts` (174) — 11 nav items, titles, active highlight, navigation, logout confirm/cancel.
- `components/MainLayout.test.ts` (81) — rendering, fetchCurrentUser-on-mount behavior.
- `components/StatusTag.test.ts` (96) — all 10 status labels, colors, unknown fallback.
- `router/guards.test.ts` (141) — public routes, token redirect, permission allow, boss bypass (`dashboard:view`), no-permission-meta route.
- `stores/auth.test.ts` (232) — initial state from localStorage, isBoss, login success/failure, fetchCurrentUser, doLogout, clearAuth, hasPermission.
- `stores/customer.test.ts` (261) — initial state, fetchList filters/loading, create/update/remove/changeStatus/changeLevel/assign, selectCustomer.
- `views/CustomerView.test.ts` (253) — panels, search, status tabs, fetchList on mount, cards, add dialog, select-customer detail.
- `views/DashboardView.test.ts` (166) — title, 8 KPI cards, chart areas, all 5 API calls on mount, KPI updates, error handling, echarts.init.
- `views/LoginView.test.ts` (186) — rendering, login flow, success redirect, loading flag on success/failure.

## Notable cross-cutting facts
- Token persistence is **localStorage only** (keys `access_token`, `refresh_token`, `permissions`); no cookie/sessionStorage.
- Dev request flow: browser → `:3000` → axios baseURL `/api/v1/...` → vite proxy `/api` → `http://localhost:8080/api/v1/...` (no path rewrite).
- The router permission check never blocks (final unconditional `next()` at `src/router/index.ts:106`); sidebar does not filter items by permission either — only the token gate is enforced client-side.
- `VITE_API_BASE_URL` env type is declared (`src/env.d.ts:10`) but unused; no `.env*` files exist in `frontend/`.