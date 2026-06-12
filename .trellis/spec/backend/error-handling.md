# Error Handling

> `R<T>` response wrapper, `BizException`, `ErrorCode` enum, and global exception handler.

---

## Response Wrapper: `R<T>`

All controller and service methods return `R<T>`:

```java
// backend/tikphone-common/.../result/R.java
@Data
public class R<T> implements Serializable {
    private int code;
    private String message;
    private T data;

    public static <T> R<T> ok(T data) { /* code=200 */ }
    public static <T> R<T> fail(ErrorCode errorCode) { /* from enum */ }
    public static <T> R<T> fail(int code, String message) { /* custom */ }
}
```

**Rules**:
- Success: `return R.ok(data)` or `return R.ok()` (no data).
- Pagination: `return R.ok(PageResult.of(records, total, current, size))`.
- Business error: `throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND)`.
- Never return `ResponseEntity` directly — always wrap in `R<T>`.

---

## Error Codes

```java
// backend/tikphone-common/.../result/ErrorCode.java
@Getter
@AllArgsConstructor
public enum ErrorCode {
    SUCCESS(200, "success"),
    BAD_REQUEST(400, "Bad request"),
    UNAUTHORIZED(401, "Unauthorized"),

    // Business codes: module-specific ranges
    AUTH_LOGIN_FAILED(1001, "Invalid username or password"),
    CUSTOMER_NOT_FOUND(2001, "Customer not found"),
    CUSTOMER_PHONE_EXISTS(2002, "Customer phone number already exists"),
    // ...

    private final int code;
    private final String message;
}
```

**Code ranges**:
- `1xxx`: Auth/system errors
- `2xxx`: CRM errors
- `3xxx`: Sales errors
- `4xxx`: Inventory errors
- `5xxx`: Integration errors

When adding a new error code, follow the module range convention.

---

## Business Exceptions

```java
// backend/tikphone-common/.../exception/BizException.java
@Getter
public class BizException extends RuntimeException {
    private final int code;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }
}
```

**Usage**: Throw `BizException` in service layer for business rule violations:

```java
if (existingCustomer != null) {
    throw new BizException(ErrorCode.CUSTOMER_PHONE_EXISTS);
}
```

Do **not** use `BizException` for validation errors — let Spring's `@Valid` handle those.

---

## Global Exception Handler

```java
// backend/tikphone-common/.../exception/GlobalExceptionHandler.java
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<R<Void>> handleBizException(BizException e, HttpServletRequest request) {
        log.warn("BizException: {} - {}", e.getCode(), e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(R.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<R<Void>> handleValidation(MethodArgumentNotValidException e) {
        String errors = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(R.fail(ErrorCode.VALIDATION_ERROR.getCode(), errors));
    }
}
```

The handler converts all exceptions into `R<T>` responses automatically.

---

## Validation Pattern

Use Jakarta validation annotations on DTOs:

```java
@Data
public class LoginDTO {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;
}
```

In controllers, apply `@Valid`:

```java
@PostMapping("/login")
public R<LoginVO> login(@RequestBody @Valid LoginDTO dto) { ... }
```

---

## Common Mistakes

| Mistake | Correct approach |
|---------|-----------------|
| Returning `ResponseEntity<R<T>>` with non-200 for business errors | Throw `BizException`, let `GlobalExceptionHandler` convert it |
| Catching exceptions in service and returning `R.fail()` | Throw `BizException` — cleaner, auto-handled |
| Using generic `RuntimeException` for business errors | Use `BizException(ErrorCode.XXX)` for typed, coded errors |
| Validating in service when DTO annotations suffice | Use `@Valid` + Jakarta annotations on DTOs |
| Adding error codes without module-range convention | Follow `1xxx`–`5xxx` range per module |

---

## Reference Files

- `R.java`: `backend/tikphone-common/src/main/java/com/tikphone/common/result/R.java`
- `ErrorCode.java`: `backend/tikphone-common/src/main/java/com/tikphone/common/result/ErrorCode.java`
- `BizException.java`: `backend/tikphone-common/src/main/java/com/tikphone/common/exception/BizException.java`
- `GlobalExceptionHandler.java`: `backend/tikphone-common/src/main/java/com/tikphone/common/exception/GlobalExceptionHandler.java`
- DTO validation example: `backend/tikphone-system/src/main/java/com/tikphone/system/dto/LoginDTO.java`
