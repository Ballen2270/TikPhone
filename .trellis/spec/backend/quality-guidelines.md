# Quality Guidelines

> Code standards, required patterns, forbidden patterns, and security checklist.

---

## Required Patterns

### 1. Always Extend Base Classes

- Entities → extend `BaseEntity` (audit fields, soft delete, optimistic lock).
- Controllers → extend `BaseController` (current user/org context).
- Services → extend `ServiceImpl<Mapper, Entity>` (CRUD shortcuts).
- Mappers → extend `BaseMapper<Entity>` (MyBatis Plus CRUD).

### 2. Always Return `R<T>`

Controllers and services always return `R<T>` or `R<PageResult<T>>`.

### 3. Constructor Injection via Lombok

Use `@RequiredArgsConstructor` + `private final` fields. Do not use `@Autowired`.

```java
@RestController
@RequiredArgsConstructor
public class CustomerController extends BaseController {
    private final CustomerService customerService;
}
```

### 4. Security on Every Endpoint

All endpoints must have `@PreAuthorize`:

```java
@PreAuthorize("hasAuthority('crm:customer:view')")
@GetMapping
public R<PageResult<Customer>> list(...) { ... }
```

Permission naming: `{module}:{entity}:{action}` (e.g. `crm:customer:view`, `crm:customer:edit`).

### 5. Swagger Annotations

Controllers use `@Tag` at class level, `@Operation` on each method:

```java
@Tag(name = "Customer Management", description = "CRM customer CRUD")
@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController extends BaseController { ... }
```

### 6. Transactional Writes

Service methods that perform writes must use `@Transactional`:

```java
@Transactional
public R<Customer> createCustomer(Customer customer) { ... }
```

---

## Forbidden Patterns

| Pattern | Reason |
|---------|--------|
| `@Autowired` field injection | Use `@RequiredArgsConstructor` + `private final` |
| `QueryWrapper` with string columns | Use `LambdaQueryWrapper<Entity>` for compile-time safety |
| Raw SQL in code | Use MyBatis Plus wrappers or Flyway migrations |
| Returning entities directly without `R<T>` | Breaks API contract for frontend |
| `System.out.println()` for logging | Use SLF4J (`log`) |
| Catching and swallowing exceptions silently | At minimum log.warn, or rethrow |
| Creating tables without audit columns | All tables need `create_time`, `update_time`, `created_by`, `updated_by`, `is_deleted`, `version` |
| Hardcoded credentials or secrets | Use environment variables or config |

---

## API Design Conventions

- URL pattern: `/api/v1/{module}/{resource}` (e.g. `/api/v1/customers`)
- Sub-resources: `/api/v1/customers/{id}/status`
- Pagination params: `page` (1-based), `size` (default 20, max 100)
- HTTP methods: `GET` (read), `POST` (create), `PUT` (update), `DELETE` (soft delete)

---

## Security Checklist

- [ ] Every endpoint has `@PreAuthorize` or is explicitly public in `SecurityConfig`
- [ ] JWT tokens validated via `JwtAuthenticationFilter`
- [ ] No sensitive data in URL query params (use request body for PII)
- [ ] DTOs use `@Valid` with Jakarta validation
- [ ] `SecurityUtil.getCurrentUserId()` used to enforce org-level data isolation

---

## Code Review Checklist

- [ ] New entities extend `BaseEntity`
- [ ] New mappers extend `BaseMapper<Entity>`
- [ ] New services extend `ServiceImpl<Mapper, Entity>`
- [ ] All controller methods return `R<T>`
- [ ] Permission string follows `{module}:{entity}:{action}` format
- [ ] Flyway migration file created for any schema change
- [ ] No `@Autowired` — using `@RequiredArgsConstructor`
- [ ] Queries use `LambdaQueryWrapper`, not string-based `QueryWrapper`

---

## Reference Files

- BaseEntity: `backend/tikphone-common/src/main/java/com/tikphone/common/base/BaseEntity.java`
- BaseController: `backend/tikphone-common/src/main/java/com/tikphone/common/base/BaseController.java`
- CustomerController (reference controller): `backend/tikphone-crm/src/main/java/com/tikphone/crm/controller/CustomerController.java`
- CustomerService (reference service): `backend/tikphone-crm/src/main/java/com/tikphone/crm/service/CustomerService.java`
