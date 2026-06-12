# State Management

> Pinia setup stores, API integration, loading states, and data flow patterns.

---

## Store Definition: Setup API

All stores use the **Setup API** (function-based) style, not the Options API:

```typescript
// frontend/src/stores/customer.ts
export const useCustomerStore = defineStore('customer', () => {
  // State — refs
  const list = ref<Customer[]>([])
  const current = ref<Customer | null>(null)
  const total = ref(0)
  const loading = ref(false)

  // Filter state
  const filters = ref({
    page: 1,
    size: 20,
    keyword: '',
    status: undefined as number | undefined,
  })

  // Getters — computed
  const isEmpty = computed(() => list.value.length === 0)

  // Actions — async functions calling API
  async function fetchList(): Promise<void> {
    loading.value = true
    try {
      const params: Record<string, any> = {
        page: filters.value.page,
        size: filters.value.size,
      }
      if (filters.value.keyword) params.keyword = filters.value.keyword
      const result = await getCustomers(params)
      list.value = result.records
      total.value = result.total
    } finally {
      loading.value = false
    }
  }

  async function create(data: Partial<Customer>): Promise<Customer> {
    const c = await createCustomer(data)
    await fetchList() // Refresh list after mutation
    return c
  }

  // Expose
  return {
    list, current, total, loading, filters,
    isEmpty,
    fetchList, fetchDetail, create, update, remove,
  }
})
```

---

## Store Patterns

### State

- `ref<T>()` for primitives, `ref<T[]>([])` for lists, `ref<T | null>(null)` for objects.
- Filter state lives in the store so pagination and search persist across component remounts.

### Getters

- `computed()` for derived state.
- Must be read-only — do not mutate state in computed.

### Actions

- `async function` calling API layer functions.
- Always set `loading.value = true` in try/finally.
- After mutations (create/update/delete), call `fetchList()` to refresh.
- Return the created/updated entity for immediate use.

### Return

- Return all state, getters, and actions from the setup function.
- Do not return internal helpers.

---

## Auth Store Pattern

The auth store handles JWT tokens and persists to `localStorage`:

```typescript
// frontend/src/stores/auth.ts
export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem('access_token') || '')
  const user = ref<CurrentUserVO | null>(null)
  const permissions = ref<string[]>([])

  const isLoggedIn = computed(() => !!token.value)
  const isBoss = computed(() => user.value?.roleCodes?.includes('BOSS') ?? false)

  async function login(username: string, password: string): Promise<LoginVO> {
    const result = await loginApi(username, password)
    token.value = result.accessToken
    user.value = result.user
    permissions.value = result.user.permissions || []
    // Persist
    localStorage.setItem('access_token', result.accessToken)
    localStorage.setItem('refresh_token', result.refreshToken)
    localStorage.setItem('permissions', JSON.stringify(permissions.value))
    return result
  }

  function hasPermission(permission: string): boolean {
    return permissions.value.includes(permission) || isBoss.value
  }

  return { token, user, permissions, isLoggedIn, isBoss, login, doLogout, hasPermission }
})
```

Key patterns:
- Token persistence in `localStorage` for session survival across page reloads.
- `isBoss` grants all permissions automatically.
- `hasPermission()` used in router guard and component-level checks.

---

## Data Flow

```
Component event → Store action → API function → Axios → Backend
                                                  ↓
Component ← Store state ← API response ← Axios interceptor (unwrap R<T>.data)
```

1. Component triggers a store action (e.g. `customerStore.fetchList()`).
2. Store action calls an API function (e.g. `getCustomers(params)`).
3. Axios interceptor unwraps `R<T>.data` on success — the store receives `T` directly.
4. Store updates its reactive state.
5. Component re-renders via reactive binding.

---

## Using Stores in Components

```vue
<script setup lang="ts">
import { useCustomerStore } from '@/stores/customer'

const customerStore = useCustomerStore()

// Access state directly in template
// {{ customerStore.list }}
// {{ customerStore.loading }}

// Call actions
onMounted(() => customerStore.fetchList())
</script>
```

Do not destructure store state with `storeToRefs` unless you need to pass individual refs to child components — direct access (`customerStore.list`) is the local convention.

---

## Common Mistakes

| Mistake | Correct approach |
|---------|-----------------|
| Options API store (`defineStore('x', { state, actions })`) | Setup API: `defineStore('x', () => { ... })` |
| Not using try/finally for loading state | `loading.value = true; try { ... } finally { loading.value = false }` |
| Not refreshing list after mutation | Call `fetchList()` after create/update/delete |
| Storing API tokens in Pinia only | Persist to `localStorage` for session survival |
| Calling API directly in components | Route through store actions for consistent state |

---

## Reference Files

- Customer store: `frontend/src/stores/customer.ts`
- Auth store: `frontend/src/stores/auth.ts`
- API layer: `frontend/src/api/index.ts`
- Type definitions: `frontend/src/types/index.ts`
