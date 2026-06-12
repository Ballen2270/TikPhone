# Quality Guidelines

> Required patterns, forbidden patterns, and code review checklist for the Vue 3 frontend.

---

## Required Patterns

### 1. Composition API with `<script setup lang="ts">`

All components must use `<script setup lang="ts">`. No Options API.

```vue
<script setup lang="ts">
// Correct
</script>

<script>
// Forbidden — Options API
export default { data() { ... } }
</script>
```

### 2. TypeScript Throughout

- All variables, function params, and return types should be typed.
- Use `import type { ... }` for type-only imports.
- API functions must have explicit return types (e.g. `Promise<Customer>`).

### 3. Element Plus for All UI Components

- Use Element Plus components for tables, forms, dialogs, buttons, messages.
- Do not create custom UI primitives when Element Plus provides one.
- Use `ElMessage.success()` / `ElMessage.error()` for user notifications.

### 4. Loading States on Data Fetches

Every data fetch must show a loading indicator:

```typescript
loading.value = true
try {
  const result = await fetchData()
  // use result
} finally {
  loading.value = false
}
```

In templates: `v-loading="store.loading"` on tables and containers.

### 5. Scoped Styles

Every component with styles must use `<style scoped lang="scss">`.

---

## Forbidden Patterns

| Pattern | Reason |
|---------|--------|
| Options API (`export default { ... }`) | Project uses Composition API exclusively |
| `any` type without justification | Use specific types or `unknown` |
| Inline styles (`style="..."`) | Use scoped SCSS classes |
| Direct DOM manipulation (`document.getElementById`) | Use Vue refs and reactive state |
| `v-html` with user input | XSS risk — use `v-text` or `{{ }}` interpolation |
| Storing sensitive data in component state | Tokens go to `localStorage`, not reactive state |
| API calls in components (bypassing stores) | All API calls go through store actions |
| Hardcoded API URLs | Use relative paths (proxied via Vite dev server) |

---

## Code Review Checklist

- [ ] Uses `<script setup lang="ts">` — not Options API
- [ ] All data fetched through store actions, not direct API calls
- [ ] Loading states shown during async operations (`v-loading`, `:loading`)
- [ ] Form validation uses Element Plus `rules` + `FormInstance`
- [ ] Error handling: no duplicate error messages (Axios interceptor handles API errors)
- [ ] Types are explicit — no unnecessary `any`
- [ ] Styles are scoped (`<style scoped lang="scss">`)
- [ ] Auto-imported APIs not manually imported (`ref`, `computed`, `onMounted`)
- [ ] New routes added with lazy loading (`() => import(...)`)
- [ ] Permission check on new routes (`meta.permission`)

---

## Reference Files

- CustomerView (reference page): `frontend/src/views/customer/CustomerView.vue`
- LoginView (reference form/validation): `frontend/src/views/login/LoginView.vue`
- Vite config (auto-import setup): `frontend/vite.config.ts`
