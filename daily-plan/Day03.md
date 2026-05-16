# Day 3 — Custom Exceptions, Checked vs Unchecked & Global Exception Handling
**Phase 4 | Time: 30–45 mins**

---

## 1. Why Custom Exceptions?

Built-in exceptions like `IllegalArgumentException` are generic.
Custom exceptions give **meaningful names** that describe your domain:

```
IllegalArgumentException  ←  generic
UserNotFoundException     ←  domain-specific, self-documenting
InsufficientFundsException ← immediately tells you what went wrong
```

---

## 2. Creating Custom Exceptions

### Unchecked Custom Exception (most common in Spring Boot)

Extend `RuntimeException` — callers don't need to catch or declare it.

```java
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String message) {
        super(message);
    }

    public UserNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

Usage:
```java
public User findById(Long id) {
    User user = userRepository.findById(id);
    if (user == null) {
        throw new UserNotFoundException("User not found with id: " + id);
    }
    return user;
}
```

### Checked Custom Exception

Extend `Exception` — callers MUST catch or declare it.

```java
public class InsufficientFundsException extends Exception {

    private double shortfall;

    public InsufficientFundsException(String message, double shortfall) {
        super(message);
        this.shortfall = shortfall;
    }

    public double getShortfall() {
        return shortfall;
    }
}
```

Usage:
```java
public void transfer(double amount) throws InsufficientFundsException {
    if (amount > balance) {
        double shortfall = amount - balance;
        throw new InsufficientFundsException("Not enough funds", shortfall);
    }
    balance -= amount;
}
```

---

## 3. Exception with Custom Fields

Add extra data to your exceptions:

```java
public class ApiException extends RuntimeException {

    private final int statusCode;
    private final String errorCode;

    public ApiException(String message, int statusCode, String errorCode) {
        super(message);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
    }

    public int getStatusCode() { return statusCode; }
    public String getErrorCode() { return errorCode; }
}
```

---

## 4. Checked vs Unchecked — When to Use Which

| | Checked | Unchecked |
|--|---------|-----------|
| Extends | `Exception` | `RuntimeException` |
| Compiler enforces | Yes | No |
| Use when | Caller can realistically recover | Programming bug or unrecoverable |
| Examples | `IOException`, `SQLException` | `NPE`, `IllegalArgumentException` |
| Spring Boot preference | Rare | **Very common** |

**Spring Boot uses unchecked almost exclusively** in service/controller layers because:
- Cleaner code — no `throws` declarations everywhere
- `@ControllerAdvice` handles them globally
- `@Transactional` automatically rolls back on `RuntimeException`

---

## 5. Global Exception Handling Concept

Instead of catching exceptions in every method, you handle them in **one central place**.

### The Problem (without global handling)
```java
@RestController
public class UserController {

    @GetMapping("/users/{id}")
    public ResponseEntity<User> getUser(@PathVariable Long id) {
        try {
            User user = userService.findById(id);
            return ResponseEntity.ok(user);
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(404).build();  // repeated in every method!
        }
    }

    @GetMapping("/users/{id}/orders")
    public ResponseEntity<List<Order>> getUserOrders(@PathVariable Long id) {
        try {
            // same try-catch again... and again...
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(404).build();
        }
    }
}
```

### The Solution — Global Exception Handler (Spring Boot pattern)
```java
// One class handles all exceptions for all controllers
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(UserNotFoundException e) {
        ErrorResponse error = new ErrorResponse("NOT_FOUND", e.getMessage());
        return ResponseEntity.status(404).body(error);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException e) {
        ErrorResponse error = new ErrorResponse("BAD_REQUEST", e.getMessage());
        return ResponseEntity.status(400).body(error);
    }

    @ExceptionHandler(Exception.class)  // catch-all
    public ResponseEntity<ErrorResponse> handleGeneral(Exception e) {
        ErrorResponse error = new ErrorResponse("INTERNAL_ERROR", "Something went wrong");
        return ResponseEntity.status(500).body(error);
    }
}
```

Now your controllers become clean:
```java
@GetMapping("/users/{id}")
public ResponseEntity<User> getUser(@PathVariable Long id) {
    User user = userService.findById(id);  // throws UserNotFoundException if not found
    return ResponseEntity.ok(user);        // GlobalExceptionHandler catches it
}
```

### Error Response DTO
```java
public class ErrorResponse {
    private String code;
    private String message;
    private LocalDateTime timestamp;

    public ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }
    // getters...
}
```

---

## 6. Full Exception Hierarchy Example

```java
// Base exception for your application
public class AppException extends RuntimeException {
    public AppException(String message) { super(message); }
    public AppException(String message, Throwable cause) { super(message, cause); }
}

// Specific exceptions extend the base
public class UserNotFoundException extends AppException {
    public UserNotFoundException(Long id) {
        super("User not found with id: " + id);
    }
}

public class DuplicateEmailException extends AppException {
    public DuplicateEmailException(String email) {
        super("Email already exists: " + email);
    }
}

public class OrderNotFoundException extends AppException {
    public OrderNotFoundException(Long id) {
        super("Order not found with id: " + id);
    }
}
```

This hierarchy lets you catch at different levels:
```java
catch (UserNotFoundException e) { }   // specific
catch (AppException e) { }            // any app exception
catch (RuntimeException e) { }        // any runtime exception
```

---

## Today's Practice (10 mins)

Build a mini exception system:

1. Create `AppException extends RuntimeException`
2. Create `ProductNotFoundException extends AppException`
3. Create `OutOfStockException extends AppException` with a `quantity` field
4. Write a `ProductService` class with `getProduct(int id)` and `purchase(int id, int qty)` methods
5. Test it with try-catch

```java
// ProductService
public class ProductService {
    private Map<Integer, Integer> stock = new HashMap<>();

    public ProductService() {
        stock.put(1, 10);
        stock.put(2, 0);
    }

    public int getProduct(int id) {
        if (!stock.containsKey(id)) {
            throw new ProductNotFoundException("Product not found: " + id);
        }
        return stock.get(id);
    }

    public void purchase(int id, int qty) {
        int available = getProduct(id);
        if (available < qty) {
            throw new OutOfStockException("Not enough stock", available);
        }
        stock.put(id, available - qty);
        System.out.println("Purchased " + qty + " units of product " + id);
    }
}
```

---

## Spring Boot Connection
- `UserNotFoundException`, `OrderNotFoundException` = your real Spring Boot exceptions
- `@ControllerAdvice` + `@ExceptionHandler` = the global handler you'll write daily
- `@ResponseStatus(HttpStatus.NOT_FOUND)` can be added to custom exceptions
- Spring Data throws `EmptyResultDataAccessException` which you wrap in custom ones

---

## Key Takeaways
- Custom exceptions = domain-meaningful, carry extra data, extend `RuntimeException` in Spring
- Prefer unchecked in service layer for clean code + transaction support
- Global exception handling via `@ControllerAdvice` eliminates repetitive try-catch
- Build a hierarchy: `AppException` → `UserNotFoundException` → specific subtypes
