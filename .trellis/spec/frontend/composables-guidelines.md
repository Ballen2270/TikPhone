# Composables & Shared Logic

> When to use composables vs Pinia stores for shared logic.

---

## Current Architecture

The project currently uses **Pinia stores** for all shared stateful logic. There are no custom composables yet. The `src/utils/` directory exists but is empty — utility functions are kept inline in stores and components.

---

## When to Use a Pinia Store

Use a Pinia store when:
- Data is shared across multiple components or pages.
- Data comes from an API and needs loading/error states.
- The state needs to persist during the session (e.g. auth, customer list).
- You need CRUD operations that mutate server state.

Reference: [State Management](./state-management.md)

---

## When to Create a Composable

Create a composable (`src/composables/useXxx.ts`) when:
- You have **reusable stateful logic** that doesn't need global state.
- The logic is used in multiple components but each instance is independent.
- Examples: form validation helpers, keyboard shortcuts, clipboard access, debounced search.

### Composable Pattern

```typescript
// src/composables/useDebouncedSearch.ts
export function useDebouncedSearch(delay = 300) {
  const keyword = ref('')
  let timer: ReturnType<typeof setTimeout>

  const debouncedSearch = (callback: () => void) => {
    clearTimeout(timer)
    timer = setTimeout(callback, delay)
  }

  onUnmounted(() => clearTimeout(timer))

  return { keyword, debouncedSearch }
}
```

### Naming Convention

- File: `src/composables/useXxx.ts`
- Export: `export function useXxx(...)`
- Must start with `use` prefix.

---

## When to Use a Utility Function

Create a plain utility (`src/utils/xxx.ts`) when:
- The function is **pure** — no reactive state, no side effects.
- Examples: date formatting, number formatting, string transforms.

```typescript
// src/utils/format.ts
export function formatPhone(phone: string): string {
  return phone.replace(/(\d{4})(\d{3})(\d{4})/, '$1 $2 $3')
}
```

---

## Decision Flowchart

```
Need shared logic?
├── Global state + API calls? → Pinia store (src/stores/)
├── Reusable stateful logic, per-instance? → Composable (src/composables/)
└── Pure function, no state? → Utility (src/utils/)
```

---

## Common Mistakes

| Mistake | Correct approach |
|---------|-----------------|
| Putting all logic in the component | Extract to store or composable |
| Creating a store for local-only state | Use `ref()` in the component or a composable |
| Creating a composable that wraps an API call | Use a Pinia store for API-backed state |
