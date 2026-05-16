# Day 43 — Exception Handling + Annotation + Reflection: Full Simulation
**Integration Day | Time: 30–45 mins**

---

## Today's Goal

Build a mini validation framework that uses annotations + reflection — exactly like how Spring's `@Valid`, Bean Validation (`@NotNull`, `@Size`), and `@ControllerAdvice` work together.

---

## 1. Build the Validation Annotations

```java
import java.lang.annotation.*;

// @NotNull — field cannot be null
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface NotNull {
    String message() default "Field cannot be null";
}

// @NotBlank — must not be null or blank
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface NotBlank {
    String message() default "Field cannot be blank";
}

// @Size — string length bounds
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Size {
    int min() default 0;
    int max() default Integer.MAX_VALUE;
    String message() default "Size must be between {min} and {max}";
}

// @Min — numeric minimum value
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Min {
    long value();
    String message() default "Value must be >= {value}";
}

// @Email — basic email format
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Email {
    String message() default "Must be a valid email address";
}
```

---

## 2. Custom Exceptions

```java
import java.util.*;

// A single field violation
class ConstraintViolation {
    private final String field;
    private final String message;
    private final Object rejectedValue;

    ConstraintViolation(String field, String message, Object rejectedValue) {
        this.field = field;
        this.message = message;
        this.rejectedValue = rejectedValue;
    }

    @Override
    public String toString() {
        return field + ": " + message + " (rejected: " + rejectedValue + ")";
    }

    public String getField() { return field; }
    public String getMessage() { return message; }
}

// Thrown when validation fails — contains all violations
class ValidationException extends RuntimeException {
    private final List<ConstraintViolation> violations;

    ValidationException(List<ConstraintViolation> violations) {
        super("Validation failed with " + violations.size() + " error(s)");
        this.violations = violations;
    }

    public List<ConstraintViolation> getViolations() { return violations; }
}
```

---

## 3. The Validator Engine (Reflection)

```java
import java.lang.reflect.Field;
import java.util.*;
import java.util.regex.*;

class Validator {

    public static void validate(Object obj) {
        List<ConstraintViolation> violations = new ArrayList<>();

        for (Field field : obj.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            Object value;
            try { value = field.get(obj); }
            catch (IllegalAccessException e) { continue; }

            String fieldName = field.getName();

            // Check @NotNull
            if (field.isAnnotationPresent(NotNull.class)) {
                if (value == null) {
                    violations.add(new ConstraintViolation(fieldName,
                        field.getAnnotation(NotNull.class).message(), value));
                    continue;  // skip other checks if null
                }
            }

            // Check @NotBlank
            if (field.isAnnotationPresent(NotBlank.class)) {
                if (value == null || value.toString().isBlank()) {
                    violations.add(new ConstraintViolation(fieldName,
                        field.getAnnotation(NotBlank.class).message(), value));
                    continue;
                }
            }

            // Check @Size
            if (field.isAnnotationPresent(Size.class) && value != null) {
                Size size = field.getAnnotation(Size.class);
                int length = value.toString().length();
                if (length < size.min() || length > size.max()) {
                    String msg = size.message()
                        .replace("{min}", String.valueOf(size.min()))
                        .replace("{max}", String.valueOf(size.max()));
                    violations.add(new ConstraintViolation(fieldName, msg, value));
                }
            }

            // Check @Min
            if (field.isAnnotationPresent(Min.class) && value instanceof Number) {
                Min min = field.getAnnotation(Min.class);
                long numVal = ((Number) value).longValue();
                if (numVal < min.value()) {
                    String msg = min.message().replace("{value}", String.valueOf(min.value()));
                    violations.add(new ConstraintViolation(fieldName, msg, value));
                }
            }

            // Check @Email
            if (field.isAnnotationPresent(Email.class) && value != null) {
                String emailRegex = "^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$";
                if (!value.toString().matches(emailRegex)) {
                    violations.add(new ConstraintViolation(fieldName,
                        field.getAnnotation(Email.class).message(), value));
                }
            }
        }

        if (!violations.isEmpty()) {
            throw new ValidationException(violations);
        }
    }
}
```

---

## 4. Apply Annotations to a DTO

```java
class RegisterRequest {
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 50, message = "Name must be 2-50 characters")
    private String name;

    @NotBlank
    @Email(message = "Please provide a valid email")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @NotNull(message = "Age is required")
    @Min(value = 18, message = "Must be 18 or older")
    private Integer age;

    private String phone;  // no annotations — optional

    // Constructor, getters
    RegisterRequest(String name, String email, String password, Integer age, String phone) {
        this.name = name; this.email = email; this.password = password;
        this.age = age; this.phone = phone;
    }
}
```

---

## 5. Global Exception Handler Simulation

```java
class GlobalExceptionHandler {

    public static String handle(Exception e) {
        if (e instanceof ValidationException ve) {
            return formatValidationError(ve);
        } else if (e instanceof RuntimeException re) {
            return formatError(400, re.getMessage());
        } else {
            return formatError(500, "Internal server error");
        }
    }

    private static String formatValidationError(ValidationException e) {
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP 400 Bad Request\n");
        sb.append("Validation Errors:\n");
        e.getViolations().forEach(v ->
            sb.append("  - ").append(v).append("\n"));
        return sb.toString();
    }

    private static String formatError(int status, String message) {
        return "HTTP " + status + "\nError: " + message;
    }
}
```

---

## 6. Test It All Together

```java
public class ValidationDemo {
    public static void main(String[] args) {

        // Test 1: Valid request
        System.out.println("=== Test 1: Valid ===");
        try {
            RegisterRequest req = new RegisterRequest("Alice", "alice@email.com", "password123", 25, null);
            Validator.validate(req);
            System.out.println("Validation passed!");
        } catch (ValidationException e) {
            System.out.println(GlobalExceptionHandler.handle(e));
        }

        // Test 2: Multiple violations
        System.out.println("\n=== Test 2: Multiple Violations ===");
        try {
            RegisterRequest req = new RegisterRequest(
                "",           // blank name
                "not-an-email",  // bad email
                "123",        // too short password
                15,           // under 18
                null
            );
            Validator.validate(req);
        } catch (ValidationException e) {
            System.out.println(GlobalExceptionHandler.handle(e));
        }

        // Test 3: Null age
        System.out.println("\n=== Test 3: Null Field ===");
        try {
            RegisterRequest req = new RegisterRequest("Bob", "bob@email.com", "securePass", null, null);
            Validator.validate(req);
        } catch (ValidationException e) {
            System.out.println(GlobalExceptionHandler.handle(e));
        }
    }
}
```

**Expected Output for Test 2:**
```
HTTP 400 Bad Request
Validation Errors:
  - name: Name is required (rejected: )
  - email: Please provide a valid email (rejected: not-an-email)
  - password: Password must be at least 8 characters (rejected: 123)
  - age: Must be 18 or older (rejected: 15)
```

---

## 7. How Spring Boot Does This

What you just built is the essence of:

| Your Code | Spring Boot Equivalent |
|-----------|----------------------|
| `@NotBlank`, `@Size`, `@Email` | `jakarta.validation.constraints.*` |
| `Validator.validate()` | Bean Validation framework (Hibernate Validator) |
| `ValidationException` | `MethodArgumentNotValidException` |
| `GlobalExceptionHandler` | `@ControllerAdvice` |
| Reflection field scan | Same — Hibernate Validator uses reflection |

In Spring Boot, you just add `@Valid` on the controller parameter and Bean Validation + `@ControllerAdvice` handle the rest automatically.

---

## Key Takeaways
- Annotations + Reflection = the backbone of frameworks like Spring
- `field.isAnnotationPresent()` + `field.getAnnotation()` = read annotation at runtime
- `setAccessible(true)` allows access to private fields
- A validation framework collects all violations, then throws one exception with the full list
- This is exactly how `@NotNull`, `@Valid`, `@ControllerAdvice` work in Spring Boot
