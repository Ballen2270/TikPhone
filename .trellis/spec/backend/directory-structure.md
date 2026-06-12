# Directory Structure

> Maven multi-module layout and package conventions.

---

## Module Layout

```
backend/
├── pom.xml                          # Parent POM — Spring Boot 3.3.0, Java 21
├── tikphone-common/                 # Shared: base classes, enums, utils, configs
│   └── src/main/java/com/tikphone/common/
│       ├── base/                    # BaseEntity, BaseController
│       ├── config/                  # MybatisPlusConfig, JacksonConfig, RedisConfig
│       ├── enums/                   # CustomerStatus, CustomerLevel, PaymentType, …
│       ├── exception/               # BizException, GlobalExceptionHandler
│       ├── result/                  # R<T>, PageResult<T>, ErrorCode
│       └── utils/                   # JwtUtil, SecurityUtil
├── tikphone-system/                 # Auth, users, roles, orgs, dicts
│   └── src/main/java/com/tikphone/system/
│       ├── controller/
│       ├── service/
│       ├── mapper/
│       ├── entity/
│       ├── dto/                     # Request objects (e.g. LoginDTO)
│       └── vo/                      # Response objects (e.g. LoginVO, CurrentUserVO)
├── tikphone-crm/                    # Customer lifecycle, follow-ups, quotations
│   └── src/main/java/com/tikphone/crm/
│       ├── controller/              # CustomerController, FollowUpController, …
│       ├── service/                 # CustomerService, FollowUpService, …
│       ├── mapper/
│       ├── entity/                  # Customer, CustomerNeed, FollowUpRecord, …
│       ├── dto/
│       └── vo/
├── tikphone-sales/                  # Orders, installments, payments
│   └── src/main/java/com/tikphone/sales/
│       └── (same package structure)
├── tikphone-inventory/              # Phone stock, stock-in/out records
│   └── src/main/java/com/tikphone/inventory/
│       └── (same package structure)
├── tikphone-integration/            # WhatsApp, TikTok API adapters
│   └── src/main/java/com/tikphone/integration/
│       └── (same package structure)
└── tikphone-app/                    # Spring Boot entry point + infra config
    └── src/main/
        ├── java/com/tikphone/config/   # SecurityConfig, SwaggerConfig, ShedLockConfig
        └── resources/
            ├── application.yml
            └── db/migration/            # Flyway V1__init_sys_tables.sql, …
```

---

## Adding a New Feature Module

When adding a new business domain (e.g. `tikphone-reports`):

1. Create Maven module under `backend/`, add to parent `<modules>`.
2. Depends on `tikphone-common`; depends on other modules only if needed.
3. Package: `com.tikphone.reports` with sub-packages: `controller/`, `service/`, `mapper/`, `entity/`, `dto/`, `vo/`.
4. Flyway migration: `V{N}__init_reports_tables.sql` in `tikphone-app/src/main/resources/db/migration/`.

---

## Package Conventions

| Package | Purpose | Example |
|---------|---------|---------|
| `controller/` | REST endpoints, request/response mapping | `CustomerController.java` |
| `service/` | Business logic, extends `ServiceImpl<Mapper, Entity>` | `CustomerService.java` |
| `mapper/` | MyBatis Plus mapper interfaces | `CustomerMapper.java` |
| `entity/` | Database entity classes, extends `BaseEntity` | `Customer.java` |
| `dto/` | Inbound request objects with validation annotations | `LoginDTO.java` |
| `vo/` | Outbound response view objects | `LoginVO.java` |

---

## Naming Conventions

- **Java files**: PascalCase — `CustomerService.java`, `CustomerController.java`
- **Packages**: lowercase — `com.tikphone.crm.controller`
- **DB tables**: snake_case — `customer`, `follow_up_record`, `sales_order`
- **System tables**: `sys_` prefix — `sys_user`, `sys_role`

---

## Reference Files

- Parent POM: `backend/pom.xml`
- Common base: `backend/tikphone-common/src/main/java/com/tikphone/common/base/BaseEntity.java`
- CRM module (reference for new modules): `backend/tikphone-crm/`
