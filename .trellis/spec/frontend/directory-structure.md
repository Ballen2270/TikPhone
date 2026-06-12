# Directory Structure

> Vue 3 project layout and where to place new files.

---

## Project Layout

```
frontend/
├── public/                          # Static assets served as-is
├── src/
│   ├── api/                         # Axios API client functions
│   │   ├── index.ts                 # Axios instance + interceptors
│   │   ├── auth.ts                  # Auth API (login, refresh)
│   │   ├── customer.ts              # Customer CRUD API
│   │   └── dashboard.ts             # Dashboard API
│   ├── assets/
│   │   └── styles/
│   │       └── global.scss          # Global styles, Element Plus overrides
│   ├── components/
│   │   ├── common/                  # Shared UI components (StatusTag, …)
│   │   └── layout/                  # Layout components (MainLayout, AppSidebar)
│   ├── views/                       # Page-level components (route targets)
│   │   ├── login/LoginView.vue
│   │   ├── customer/CustomerView.vue
│   │   └── dashboard/DashboardView.vue
│   ├── stores/                      # Pinia stores (setup API style)
│   │   ├── auth.ts                  # useAuthStore
│   │   └── customer.ts              # useCustomerStore
│   ├── router/
│   │   └── index.ts                 # Route definitions + navigation guard
│   ├── types/
│   │   └── index.ts                 # All TypeScript interfaces, enums, type maps
│   ├── utils/                       # Pure utility functions (currently empty)
│   ├── App.vue                      # Root component
│   └── main.ts                      # App bootstrap (Pinia, Router, Element Plus)
├── package.json
├── vite.config.ts                   # Vite + auto-import + proxy config
├── tsconfig.json
└── index.html
```

---

## Adding a New Feature Page

When adding a new feature (e.g. "Inventory"):

1. **API client**: Create `src/api/inventory.ts` with typed API functions.
2. **Types**: Add interfaces to `src/types/index.ts` (e.g. `PhoneStock`, `StockInRecord`).
3. **Store**: Create `src/stores/inventory.ts` with `defineStore('inventory', () => { ... })`.
4. **View**: Create `src/views/inventory/InventoryView.vue`.
5. **Route**: Add route entry in `src/router/index.ts` under MainLayout children.
6. **Sidebar**: Add navigation item in `AppSidebar.vue`.

---

## Naming Conventions

| Category | Convention | Example |
|----------|-----------|---------|
| View files | PascalCase + `View` suffix | `CustomerView.vue`, `DashboardView.vue` |
| Component files | PascalCase | `StatusTag.vue`, `AppSidebar.vue` |
| Store files | kebab-case, matches store id | `customer.ts` → `useCustomerStore` |
| API files | kebab-case, matches resource | `customer.ts` → `getCustomers()` |
| Type files | `index.ts` barrel | `src/types/index.ts` |
| CSS classes | kebab-case, BEM-like | `.customer-page`, `.customer-list-panel` |

---

## Auto-Import Configuration

The following are auto-imported and do **not** need explicit imports:

- **Vue APIs**: `ref`, `computed`, `onMounted`, `watch`, `reactive`, etc.
- **Vue Router**: `useRouter`, `useRoute`, `onBeforeRouteUpdate`
- **Pinia**: `defineStore`, `storeToRefs`
- **Element Plus components**: All `El*` components

**You still need to import**:
- Custom stores: `import { useCustomerStore } from '@/stores/customer'`
- API functions: `import { getCustomers } from '@/api/customer'`
- Types: `import type { Customer } from '@/types'`

Reference: `frontend/vite.config.ts`

---

## Reference Files

- Vite config: `frontend/vite.config.ts`
- Main entry: `frontend/src/main.ts`
- Router: `frontend/src/router/index.ts`
- Global styles: `frontend/src/assets/styles/global.scss`
