# Day 5 — Functional Interfaces: Predicate & Consumer
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## Built-in Functional Interfaces

Java 8 provides ready-made functional interfaces in `java.util.function` package.
You don't need to create your own for common patterns.

```
Predicate<T>    — takes T, returns boolean       → test conditions
Consumer<T>     — takes T, returns nothing       → perform action/side effect
Supplier<T>     — takes nothing, returns T       → provide a value
Function<T, R>  — takes T, returns R             → transform/convert
```

---

## 1. Predicate\<T\>

Tests a condition. Returns `true` or `false`.

```java
import java.util.function.Predicate;

Predicate<Integer> isPositive = n -> n > 0;
Predicate<String>  isEmpty    = s -> s.isEmpty();
Predicate<String>  isLong     = s -> s.length() > 5;

System.out.println(isPositive.test(5));   // true
System.out.println(isPositive.test(-3));  // false
System.out.println(isEmpty.test(""));     // true
```

### Combining Predicates

```java
Predicate<String> startsWithA = s -> s.startsWith("A");
Predicate<String> longerThan3  = s -> s.length() > 3;

// AND — both must be true
Predicate<String> combined = startsWithA.and(longerThan3);
System.out.println(combined.test("Alice"));   // true  (starts with A AND length > 3)
System.out.println(combined.test("Amy"));     // false (starts with A but length <= 3)

// OR — at least one must be true
Predicate<String> either = startsWithA.or(longerThan3);
System.out.println(either.test("Bob12345"));  // true (length > 3)

// NOT — negation
Predicate<String> notStartsWithA = startsWithA.negate();
System.out.println(notStartsWithA.test("Bob"));  // true
```

### Predicate with Collections (most common use)

```java
List<Integer> numbers = Arrays.asList(1, -2, 3, -4, 5, -6, 0);

Predicate<Integer> isPositive = n -> n > 0;

// filter the list using predicate
List<Integer> positives = numbers.stream()
    .filter(isPositive)
    .collect(Collectors.toList());

System.out.println(positives);  // [1, 3, 5]
```

### Predicate.not() — Java 11+

```java
List<String> names = Arrays.asList("Alice", "", "Bob", "", "Charlie");

// remove empty strings
List<String> nonEmpty = names.stream()
    .filter(Predicate.not(String::isEmpty))
    .collect(Collectors.toList());
```

---

## 2. Consumer\<T\>

Accepts a value, performs an action, returns nothing. Used for side effects.

```java
import java.util.function.Consumer;

Consumer<String> print   = s -> System.out.println(s);
Consumer<String> toUpper = s -> System.out.println(s.toUpperCase());
Consumer<Integer> log    = n -> System.out.println("Processing: " + n);

print.accept("Hello");    // Hello
toUpper.accept("hello");  // HELLO
log.accept(42);           // Processing: 42
```

### Chaining Consumers with andThen()

```java
Consumer<String> printLower = s -> System.out.println(s.toLowerCase());
Consumer<String> printUpper = s -> System.out.println(s.toUpperCase());

Consumer<String> both = printLower.andThen(printUpper);
both.accept("Hello");
// hello
// HELLO
```

### Consumer with forEach()

```java
List<String> users = Arrays.asList("Alice", "Bob", "Charlie");

// forEach takes a Consumer
users.forEach(user -> System.out.println("User: " + user));

// with method reference
users.forEach(System.out::println);
```

### BiConsumer\<T, U\> — accepts two arguments

```java
import java.util.function.BiConsumer;

BiConsumer<String, Integer> printNameAge =
    (name, age) -> System.out.println(name + " is " + age + " years old");

printNameAge.accept("Alice", 30);  // Alice is 30 years old

// useful for iterating Maps
Map<String, Integer> scores = new HashMap<>();
scores.put("Alice", 95);
scores.put("Bob", 87);

scores.forEach((name, score) -> System.out.println(name + ": " + score));
```

---

## 3. Predicate + Consumer Together

```java
public static <T> void processIf(List<T> list,
                                  Predicate<T> condition,
                                  Consumer<T> action) {
    for (T item : list) {
        if (condition.test(item)) {
            action.accept(item);
        }
    }
}

// Usage
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

processIf(
    numbers,
    n -> n % 2 == 0,              // Predicate: only evens
    n -> System.out.println(n)    // Consumer: print them
);
// 2, 4, 6, 8, 10
```

---

## 4. Real-world Patterns

```java
// Validation with Predicate
public class UserValidator {
    private static final Predicate<String> hasMinLength = s -> s.length() >= 8;
    private static final Predicate<String> hasDigit     = s -> s.chars().anyMatch(Character::isDigit);
    private static final Predicate<String> hasUpper     = s -> s.chars().anyMatch(Character::isUpperCase);

    private static final Predicate<String> strongPassword =
        hasMinLength.and(hasDigit).and(hasUpper);

    public boolean isPasswordValid(String password) {
        return strongPassword.test(password);
    }
}
```

```java
// Audit logging with Consumer
Consumer<Order> auditLog = order ->
    log.info("Order {} processed at {}", order.getId(), LocalDateTime.now());

Consumer<Order> sendEmail = order ->
    emailService.sendConfirmation(order.getCustomerEmail());

Consumer<Order> postProcess = auditLog.andThen(sendEmail);
postProcess.accept(completedOrder);
```

---

## Today's Practice (10 mins)

```java
import java.util.*;
import java.util.function.*;

public class Practice {
    public static void main(String[] args) {
        List<String> names = Arrays.asList("Alice", "Bob", "Charlie", "Anna", "David", "Amy");

        // 1. Predicate: names starting with "A"
        Predicate<String> startsWithA = name -> name.startsWith("A");

        // 2. Consumer: print with prefix
        Consumer<String> printFormatted = name -> System.out.println(">> " + name);

        // 3. Filter and print
        System.out.println("Names starting with A:");
        names.stream()
             .filter(startsWithA)
             .forEach(printFormatted);

        // 4. Combined predicate: starts with A AND longer than 3 chars
        Predicate<String> longNameStartsWithA = startsWithA.and(name -> name.length() > 3);
        System.out.println("\nLong names starting with A:");
        names.stream()
             .filter(longNameStartsWithA)
             .forEach(printFormatted);
    }
}
```

---

## Spring Boot Connection
- `Predicate` used in Spring Security for access control checks
- `Consumer` used in Spring's `forEach` callbacks, event handlers
- Spring Data `Specification<T>` is effectively a Predicate for queries
- `WebClient` response processing uses Consumer-style callbacks

---

## Key Takeaways
- `Predicate<T>` — test a condition, returns boolean, combine with `and()`, `or()`, `negate()`
- `Consumer<T>` — act on a value, no return, chain with `andThen()`
- `BiConsumer<T,U>` — two inputs, used with `Map.forEach()`
- Both are functional interfaces — assign a lambda, call the single method
