# Type Safety

> TypeScript interfaces, enums, API types, and validation patterns.

---

## Type Organization

All types live in a single barrel file: `frontend/src/types/index.ts`

Categories within the file:
1. **Common types** — `ApiResult<T>`, `PageResult<T>`
2. **Enums with labels** — `CustomerStatus`, `CustomerLevel`
3. **Label/color maps** — `CustomerStatusLabel`, `CustomerStatusColor`
4. **Domain models** — `Customer`, `CustomerNeed`, `FollowUpRecord`

---

## Type Patterns

### Interfaces for Domain Models

Use `interface` (not `type`) for data objects:

```typescript
export interface Customer {
  id: number
  customerNo: string
  customerName: string
  phone: string
  customerStatus: CustomerStatus
  customerLevel: CustomerLevel
  need?: CustomerNeed  // Optional nested object
}
```

### Enums for Fixed Value Sets

Use numeric enums for status fields that map to backend integer codes:

```typescript
export enum CustomerStatus {
  NEW = 1,
  CONTACTED = 2,
  NEED_CONFIRMED = 3,
  QUOTED = 4,
  CLOSED = 8,
  LOST = 10,
}
```

### Type Unions for String Literals

Use type unions for string-based classifications:

```typescript
export type CustomerLevel = 'S' | 'A' | 'B' | 'C' | 'D' | 'X'
```

### Label and Color Maps

Parallel maps for display text and styling:

```typescript
export const CustomerStatusLabel: Record<CustomerStatus, string> = {
  [CustomerStatus.NEW]: '新客户',
  [CustomerStatus.CONTACTED]: '已联系',
  // ...
}

export const CustomerStatusColor: Record<number, { bg: string; text: string }> = {
  [CustomerStatus.NEW]: { bg: '#DBEAFE', text: '#1D4ED8' },
  // ...
}
```

### API Response Types

```typescript
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}
```

Note: The Axios interceptor unwraps `ApiResult<T>.data`, so API functions return `T` directly:

```typescript
export function getCustomers(params: Record<string, any>): Promise<PageResult<Customer>> {
  return request.get('/customers', { params })
  // Returns PageResult<Customer> (not ApiResult<PageResult<Customer>>)
}
```

---

## Nullability Conventions

- Optional fields: `field?: Type` (may be undefined).
- Nullable backend fields: `field: Type | null`.
- Boolean from backend: `number` (0/1) for API compatibility.
- Default to `number | null` over `number | undefined` for backend-nullable fields.

---

## API Function Typing

Every API function must have explicit return types:

```typescript
// Good
export function getCustomer(id: number): Promise<Customer> {
  return request.get(`/customers/${id}`)
}

// Bad — missing return type
export function getCustomer(id: number) {
  return request.get(`/customers/${id}`)
}
```

Use `Partial<T>` for create/update payloads where not all fields are required:

```typescript
export function createCustomer(data: Partial<Customer>): Promise<Customer> {
  return request.post('/customers', data)
}
```

---

## Forbidden Patterns

| Pattern | Reason | Correct approach |
|---------|--------|-----------------|
| `any` without justification | Loses type safety | Use specific type, generic, or `unknown` |
| `as` type assertions | Hides type errors | Fix the type, use type guards, or validate at runtime |
| `@ts-ignore` / `@ts-nocheck | Suppresses errors | Fix the underlying type issue |
| Mixing `null` and `undefined` inconsistently | `null` for backend nullable, `undefined` for optional fields | Follow nullability conventions above |
| Defining types outside `src/types/` | Fragmented types | Keep all shared types in `src/types/index.ts` |

---

## Reference Files

- All types: `frontend/src/types/index.ts`
- API typing examples: `frontend/src/api/customer.ts`
- Store typing examples: `frontend/src/stores/customer.ts`
- Axios interceptor (unwrap pattern): `frontend/src/api/index.ts`
