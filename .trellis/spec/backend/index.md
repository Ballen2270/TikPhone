# Backend Development Guidelines

> Spring Boot 3.3 multi-module CRM backend — Java 21, MyBatis Plus, MySQL, JWT.

---

## Guidelines Index

| Guide | Description |
|-------|-------------|
| [Directory Structure](./directory-structure.md) | Maven module layout, package conventions, where new code goes |
| [Database Guidelines](./database-guidelines.md) | Entity patterns, MyBatis Plus queries, Flyway migrations, soft delete |
| [Error Handling](./error-handling.md) | `R<T>` response wrapper, `BizException`, `ErrorCode`, global handler |
| [Quality Guidelines](./quality-guidelines.md) | Required patterns, forbidden patterns, security checklist |
| [Logging Guidelines](./logging-guidelines.md) | SLF4J log levels, what to log, sensitive data rules |

---

## Quick Reference

- **Base packages**: `com.tikphone.{module}` — one per Maven module
- **Modules**: `common` → `system` → `crm` → `sales` → `inventory` → `integration` → `app`
- **Layering**: Controller → Service(`ServiceImpl`) → Mapper(`BaseMapper`) → MySQL
- **Response**: Always wrap in `R<T>`; pagination in `R<PageResult<T>>`
- **Auth**: JWT stateless + `@PreAuthorize("hasAuthority('module:entity:action')")`
- **ORM**: MyBatis Plus `LambdaQueryWrapper`; no raw XML mappers for basic CRUD

**Language**: All documentation in **English**. Code comments may be in Chinese where the team prefers.
