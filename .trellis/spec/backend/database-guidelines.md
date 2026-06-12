# Database Guidelines

> MyBatis Plus ORM, Flyway migrations, entity patterns, and query conventions.

---

## ORM: MyBatis Plus 3.5.7

All data access uses MyBatis Plus. Do not write raw SQL or XML mapper files for basic CRUD.

### Entity Pattern

Every entity extends `BaseEntity` which provides audit fields, soft delete, and optimistic locking:

```java
// backend/tikphone-common/src/main/java/com/tikphone/common/base/BaseEntity.java
@Data
public abstract class BaseEntity implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableField(fill = FieldFill.INSERT)
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;
    @TableLogic
    private Integer isDeleted;
    @Version
    private Integer version;
}
```

**Concrete entity example** (`backend/tikphone-crm/.../entity/Customer.java`):

```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("customer")
public class Customer extends BaseEntity {
    private String customerNo;
    private String customerName;
    private String phone;
    private Long assignedUserId;
    private Integer customerStatus;
    private String customerLevel;

    @TableField(exist = false)
    private String assignedUserName;

    @TableField(exist = false)
    private CustomerNeed need;
}
```

Rules:
- Always use `@TableName("table_name")`.
- Non-DB columns: annotate with `@TableField(exist = false)`.
- Use Lombok `@Data` + `@EqualsAndHashCode(callSuper = true)`.
- Do **not** add explicit getters/setters — Lombok handles this.

---

## Query Patterns

### Dynamic Queries with LambdaQueryWrapper

```java
// In service layer
LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<Customer>()
    .eq(Customer::getIsDeleted, 0)
    .eq(status != null, Customer::getCustomerStatus, status)
    .and(keyword != null, w -> w
        .like(Customer::getCustomerName, keyword)
        .or()
        .like(Customer::getPhone, keyword))
    .orderByDesc(Customer::getUpdateTime);
Page<Customer> result = this.page(new Page<>(page, size), wrapper);
```

Rules:
- Always use `LambdaQueryWrapper<Entity>`, never string-based `QueryWrapper`.
- Filter `isDeleted = 0` explicitly (or rely on `@TableLogic` auto-filter).
- Use conditional expressions `.eq(condition, column, value)` instead of if/else blocks.
- Pagination: `this.page(new Page<>(page, size), wrapper)`.

### Mapper Interfaces

```java
@Mapper
public interface CustomerMapper extends BaseMapper<Customer> {
    // Custom queries only when LambdaQueryWrapper cannot express the need
}
```

- Extend `BaseMapper<Entity>`. No XML mapper files for basic CRUD.
- Only add custom methods for complex joins or aggregations.

---

## Pagination

Pagination is handled by `MybatisPlusInterceptor` with a max limit of 100:

```java
// backend/tikphone-common/.../config/MybatisPlusConfig.java
PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
pagination.setMaxLimit(100L);
```

Return via `PageResult<T>`:

```java
return R.ok(PageResult.of(result.getRecords(), result.getTotal(),
    result.getCurrent(), result.getSize()));
```

---

## Flyway Migrations

**Directory**: `backend/tikphone-app/src/main/resources/db/migration/`

**Naming**: `V{N}__descriptive_name.sql`

Existing migrations:
- `V1__init_sys_tables.sql` — `sys_user`, `sys_role`, `sys_menu`, `sys_org`, `sys_dict`
- `V2__init_crm_tables.sql` — `customer`, `customer_need`, `follow_up_record`
- `V3__init_integration_tables.sql`
- `V4__init_sales_tables.sql` — `sales_order`, `installment_contract`
- `V5__init_inventory_tables.sql` — `phone_stock`, `stock_in_record`
- `V6__init_seed_data.sql`

### Table Naming

| Type | Convention | Examples |
|------|-----------|----------|
| System tables | `sys_` prefix | `sys_user`, `sys_role` |
| Business tables | snake_case, no prefix | `customer`, `follow_up_record` |

### Column Conventions

- Primary keys: `id BIGINT AUTO_INCREMENT`
- Audit columns: `create_time DATETIME`, `update_time DATETIME`, `created_by BIGINT`, `updated_by BIGINT`
- Soft delete: `is_deleted TINYINT DEFAULT 0`
- Optimistic lock: `version INT DEFAULT 1`
- Indexes: `idx_{table}_{column}`, unique: `uk_{table}_{column}`

### Creating a Migration

1. Determine the next version number (check existing files).
2. Create `V{N}__description.sql` in the migration directory.
3. Include `CREATE TABLE` with all standard audit columns.
4. Add appropriate indexes.

---

## Transactions

- Use `@Transactional` on service methods that perform writes.
- Read-only queries do not need `@Transactional`.

---

## Common Mistakes

| Mistake | Correct approach |
|---------|-----------------|
| Using `QueryWrapper` with string column names | Use `LambdaQueryWrapper<Entity>` for type safety |
| Writing XML mapper for simple CRUD | Extend `BaseMapper<Entity>`, use `ServiceImpl` methods |
| Forgetting `@TableLogic` soft delete filter | `@TableLogic` is on `BaseEntity` — all entities inherit it |
| Not setting `isDeleted = 0` default in Flyway | Always include `is_deleted TINYINT DEFAULT 0` |
| Creating entities without extending `BaseEntity` | All entities must extend `BaseEntity` |

---

## Reference Files

- BaseEntity: `backend/tikphone-common/src/main/java/com/tikphone/common/base/BaseEntity.java`
- MyBatis Plus config: `backend/tikphone-common/src/main/java/com/tikphone/common/config/MybatisPlusConfig.java`
- Customer entity (example): `backend/tikphone-crm/src/main/java/com/tikphone/crm/entity/Customer.java`
- CustomerService query example: `backend/tikphone-crm/src/main/java/com/tikphone/crm/service/CustomerService.java`
- Migrations: `backend/tikphone-app/src/main/resources/db/migration/`
