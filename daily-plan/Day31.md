# Day 31 — Exception Handling Deep Dive + Stream Review
**Consolidation Day | Time: 30–45 mins**

---

## Today's Goal

Combine Exception Handling (Days 1–3) with Streams (Days 7–11) in realistic scenarios. This is the kind of code you'll write daily in Spring Boot services.

---

## 1. Exception Handling in Stream Pipelines

Streams don't allow checked exceptions in lambdas. You need a wrapper.

### The Problem

```java
// COMPILE ERROR — readLine() throws IOException (checked)
List<String> lines = paths.stream()
    .map(path -> Files.readString(path))  // won't compile!
    .collect(Collectors.toList());
```

### Solution 1: Wrap in RuntimeException

```java
List<String> lines = paths.stream()
    .map(path -> {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read: " + path, e);
        }
    })
    .collect(Collectors.toList());
```

### Solution 2: Helper Method (cleaner)

```java
// Utility to wrap checked exceptions
public static <T, R> Function<T, R> wrap(ThrowingFunction<T, R> f) {
    return t -> {
        try {
            return f.apply(t);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    };
}

@FunctionalInterface
interface ThrowingFunction<T, R> {
    R apply(T t) throws Exception;
}

// Usage — now clean
List<String> lines = paths.stream()
    .map(wrap(Files::readString))
    .collect(Collectors.toList());
```

---

## 2. Handling Failures Gracefully in Streams

```java
// Process items that might fail, collect results AND errors separately
class Result<T> {
    private final T value;
    private final Exception error;

    private Result(T value, Exception error) {
        this.value = value;
        this.error = error;
    }

    static <T> Result<T> success(T value) { return new Result<>(value, null); }
    static <T> Result<T> failure(Exception e) { return new Result<>(null, e); }

    boolean isSuccess() { return error == null; }
    T getValue() { return value; }
    Exception getError() { return error; }
}

List<String> inputs = Arrays.asList("42", "hello", "10", null, "7");

List<Result<Integer>> results = inputs.stream()
    .map(s -> {
        try {
            return Result.success(Integer.parseInt(s));
        } catch (Exception e) {
            return Result.<Integer>failure(e);
        }
    })
    .collect(Collectors.toList());

List<Integer> successes = results.stream()
    .filter(Result::isSuccess)
    .map(Result::getValue)
    .collect(Collectors.toList());

List<String> errors = results.stream()
    .filter(r -> !r.isSuccess())
    .map(r -> r.getError().getMessage())
    .collect(Collectors.toList());

System.out.println("Parsed: " + successes);  // [42, 10, 7]
System.out.println("Errors: " + errors);     // [For input string: "hello", null]
```

---

## 3. Optional + Exception = Clean Null Safety

```java
public class UserService {
    private final Map<Long, User> db = new HashMap<>();

    // Returns Optional — caller decides what to do with absent value
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(db.get(id));
    }

    // Throws domain exception — caller must handle it
    public User getOrThrow(Long id) {
        return findById(id)
            .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
    }

    // Returns default — never null, never throws
    public User getOrDefault(Long id) {
        return findById(id).orElse(new GuestUser());
    }

    // Transform safely
    public Optional<String> getEmail(Long id) {
        return findById(id).map(User::getEmail);
    }
}
```

---

## 4. Stream + Custom Exception Practice

### Problem: Order Processing Pipeline

Process a list of orders. Validate each, apply discount, calculate total. Collect failures separately.

```java
class Order {
    Long id;
    double amount;
    String customerId;

    Order(Long id, double amount, String customerId) {
        this.id = id; this.amount = amount; this.customerId = customerId;
    }
}

class InvalidOrderException extends RuntimeException {
    private final Long orderId;
    InvalidOrderException(Long id, String reason) {
        super("Order " + id + " invalid: " + reason);
        this.orderId = id;
    }
}

public class OrderProcessor {

    public static void validate(Order o) {
        if (o.amount <= 0)
            throw new InvalidOrderException(o.id, "amount must be positive");
        if (o.customerId == null || o.customerId.isBlank())
            throw new InvalidOrderException(o.id, "customerId required");
    }

    public static double applyDiscount(double amount) {
        return amount > 1000 ? amount * 0.90 : amount;
    }

    public static void main(String[] args) {
        List<Order> orders = Arrays.asList(
            new Order(1L, 500.0,  "C001"),
            new Order(2L, -100.0, "C002"),   // invalid
            new Order(3L, 1500.0, "C003"),
            new Order(4L, 200.0,  ""),        // invalid
            new Order(5L, 800.0,  "C005")
        );

        Map<Boolean, List<Order>> partitioned = orders.stream()
            .collect(Collectors.partitioningBy(o -> {
                try { validate(o); return true; }
                catch (InvalidOrderException e) { System.out.println("SKIP: " + e.getMessage()); return false; }
            }));

        double totalRevenue = partitioned.get(true).stream()
            .mapToDouble(o -> applyDiscount(o.amount))
            .sum();

        System.out.println("Valid orders: " + partitioned.get(true).size());
        System.out.println("Invalid orders: " + partitioned.get(false).size());
        System.out.printf("Total revenue: %.2f%n", totalRevenue);
        // Valid: 3, Invalid: 2, Revenue: 2050.00 (500 + 1350 + 200)
    }
}
```

---

## 5. Review: Exception Best Practices

```java
// 1. Custom exception hierarchy
class AppException extends RuntimeException {
    AppException(String msg) { super(msg); }
    AppException(String msg, Throwable cause) { super(msg, cause); }
}
class ResourceNotFoundException extends AppException { ... }
class ValidationException extends AppException { ... }

// 2. Always include context in message
throw new ResourceNotFoundException("User not found with id: " + userId);
// NOT: throw new ResourceNotFoundException("Not found");

// 3. Wrap checked exceptions as RuntimeException in service layer
try {
    externalApi.call();
} catch (IOException e) {
    throw new AppException("External API call failed", e);  // preserve original cause
}

// 4. Use orElseThrow in Optional chains
User user = repo.findById(id)
    .orElseThrow(() -> new ResourceNotFoundException("User: " + id));

// 5. Global handler catches everything
@ControllerAdvice
class GlobalHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<?> handle(ResourceNotFoundException e) {
        return ResponseEntity.notFound().build();
    }
}
```

---

## Stream Quick Reference

```java
List<Employee> employees = getEmployees();

// Filter + Map
employees.stream()
    .filter(e -> e.getSalary() > 50000)
    .map(Employee::getName)
    .collect(Collectors.toList());

// Group
employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));

// Average
employees.stream().mapToDouble(Employee::getSalary).average().orElse(0);

// Top N
employees.stream()
    .sorted(Comparator.comparingDouble(Employee::getSalary).reversed())
    .limit(5)
    .collect(Collectors.toList());

// Flat + Distinct
employees.stream()
    .flatMap(e -> e.getSkills().stream())
    .distinct()
    .sorted()
    .collect(Collectors.toList());

// Partition
employees.stream()
    .collect(Collectors.partitioningBy(e -> e.getSalary() > 70000));
```

---

## Today's Challenge (15 mins)

Given a list of `String` numbers (some invalid), write a stream that:
1. Tries to parse each as Integer
2. Skips invalids (log the invalid ones)
3. Keeps only positives
4. Returns sum of top 3

```java
List<String> raw = Arrays.asList("10", "abc", "25", "-5", "100", "xyz", "7", "50");

int top3Sum = raw.stream()
    .flatMap(s -> {
        try { return Stream.of(Integer.parseInt(s)); }
        catch (NumberFormatException e) {
            System.out.println("Skipping invalid: " + s);
            return Stream.empty();
        }
    })
    .filter(n -> n > 0)
    .sorted(Comparator.reverseOrder())
    .limit(3)
    .mapToInt(Integer::intValue)
    .sum();

System.out.println("Top 3 sum: " + top3Sum);  // 100+50+25 = 175
```

---

## Key Takeaways
- Wrap checked exceptions in streams using helper methods or try-catch inside lambda
- `partitioningBy` cleanly separates valid/invalid items during processing
- `Optional.orElseThrow()` is the bridge from null-safety to exceptions
- Always include context (IDs, field values) in exception messages
- Custom exception hierarchy (`AppException` → specific) enables precise global handling
