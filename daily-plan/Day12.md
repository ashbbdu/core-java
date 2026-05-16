# Day 12 — Optional Class
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## Why Optional?

The most common Java error is `NullPointerException`. Optional is a container that may or may not hold a value — it forces you to explicitly handle the "no value" case.

```java
// Without Optional — danger of NPE
User user = findUserById(id);
System.out.println(user.getName());  // NullPointerException if user is null!

// With Optional — forces handling
Optional<User> user = findUserById(id);
user.ifPresent(u -> System.out.println(u.getName()));  // safe
```

---

## 1. Creating Optionals

```java
// Optional.of() — value must NOT be null
Optional<String> opt1 = Optional.of("Hello");       // OK
Optional<String> opt2 = Optional.of(null);           // NullPointerException!

// Optional.ofNullable() — value CAN be null
Optional<String> opt3 = Optional.ofNullable("Hello"); // present
Optional<String> opt4 = Optional.ofNullable(null);    // empty

// Optional.empty() — explicitly empty
Optional<String> opt5 = Optional.empty();
```

**Rule:** Use `Optional.ofNullable()` when the value might be null (e.g., from DB or method that can return null). Use `Optional.of()` only when you're certain the value is not null.

---

## 2. Checking Value Presence

```java
Optional<String> name = Optional.of("Alice");
Optional<String> empty = Optional.empty();

// isPresent() / isEmpty()
System.out.println(name.isPresent());   // true
System.out.println(empty.isPresent());  // false
System.out.println(empty.isEmpty());    // true (Java 11+)

// get() — only use after checking isPresent() — bad practice
if (name.isPresent()) {
    System.out.println(name.get());  // Alice
}
```

---

## 3. orElse() — Default Value

Provide a fallback when Optional is empty.

```java
Optional<String> name = Optional.ofNullable(null);

String result = name.orElse("Unknown");
System.out.println(result);  // Unknown

Optional<String> present = Optional.of("Alice");
System.out.println(present.orElse("Unknown"));  // Alice
```

---

## 4. orElseGet() — Lazy Default

Like `orElse()` but takes a `Supplier` — only computed when empty.

```java
// orElse — ALWAYS evaluates the default expression
String result1 = optional.orElse(fetchDefaultFromDatabase());  // DB call always made!

// orElseGet — ONLY evaluates when empty
String result2 = optional.orElseGet(() -> fetchDefaultFromDatabase());  // lazy, only if needed
```

**Always prefer `orElseGet` when the default is expensive to compute.**

```java
Optional<User> user = userRepository.findByEmail(email);

User foundUser = user.orElseGet(() -> createDefaultUser(email));
```

---

## 5. orElseThrow() — Throw if Empty

Throws an exception if Optional is empty. Very common in Spring Boot services.

```java
Optional<User> user = userRepository.findById(id);

// Throw with default NoSuchElementException
User foundUser = user.orElseThrow();

// Throw custom exception (preferred)
User foundUser2 = user.orElseThrow(
    () -> new UserNotFoundException("User not found: " + id)
);
```

---

## 6. ifPresent() — Execute if Value Exists

```java
Optional<String> name = Optional.of("Alice");

// Run action only if value present
name.ifPresent(n -> System.out.println("Hello, " + n));  // Hello, Alice

// Java 9+ — ifPresentOrElse
name.ifPresentOrElse(
    n -> System.out.println("Hello, " + n),
    ()  -> System.out.println("No name found")
);
```

---

## 7. map() — Transform the Value

Transforms the value inside Optional. If empty, stays empty.

```java
Optional<String> name = Optional.of("  alice  ");

Optional<String> upper = name.map(String::trim).map(String::toUpperCase);
System.out.println(upper.orElse("N/A"));  // ALICE

// Chain of transformations
Optional<User> user = findUser(id);
Optional<String> email = user.map(User::getEmail);
Optional<String> domain = user.map(User::getEmail).map(e -> e.split("@")[1]);

String emailDomain = user
    .map(User::getEmail)
    .map(e -> e.split("@")[1])
    .orElse("unknown.com");
```

---

## 8. filter() — Conditional Presence

If the predicate fails, Optional becomes empty.

```java
Optional<Integer> age = Optional.of(25);

Optional<Integer> adult = age.filter(a -> a >= 18);
System.out.println(adult.isPresent());  // true

Optional<Integer> senior = age.filter(a -> a >= 60);
System.out.println(senior.isPresent()); // false
```

---

## 9. flatMap() — Avoid Nested Optionals

When `map` would produce `Optional<Optional<T>>`, use `flatMap`:

```java
class User {
    Optional<Address> address;
    public Optional<Address> getAddress() { return address; }
}

class Address {
    Optional<String> city;
    public Optional<String> getCity() { return city; }
}

// map produces Optional<Optional<String>> — wrong
Optional<Optional<String>> wrong = user.map(u -> u.getAddress()).map(a -> a.getCity());

// flatMap flattens it
Optional<String> city = user
    .flatMap(User::getAddress)
    .flatMap(Address::getCity);

System.out.println(city.orElse("Unknown"));
```

---

## 10. Optional in Spring Boot Repository Pattern

```java
// Spring Data returns Optional<T> from findById
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}

// Service layer
@Service
public class UserService {
    private final UserRepository repo;

    public UserDTO getUserById(Long id) {
        return repo.findById(id)
            .map(user -> new UserDTO(user.getName(), user.getEmail()))
            .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
    }

    public String getUserEmailByName(String name) {
        return repo.findByEmail(name)
            .map(User::getEmail)
            .orElse("no-email@unknown.com");
    }
}
```

---

## Optional — DO and DON'T

```java
// DON'T — checking isPresent() then get() is verbose and error-prone
if (optional.isPresent()) {
    return optional.get().getName();
}

// DO — use map
return optional.map(User::getName).orElse("Unknown");

// DON'T — Optional in fields or parameters (not intended for this)
class User {
    private Optional<String> email;  // bad — use plain nullable field
}

// DO — Optional only as method return type
public Optional<User> findByEmail(String email) { ... }
```

---

## Today's Practice (10 mins)

```java
public class OptionalPractice {
    // Simulate a user database
    static Map<Integer, String> users = Map.of(1, "Alice", 2, "Bob", 3, "Charlie");

    public static Optional<String> findUser(int id) {
        return Optional.ofNullable(users.get(id));
    }

    public static void main(String[] args) {
        // 1. Get user or default
        String user1 = findUser(1).orElse("Guest");
        System.out.println(user1);  // Alice

        String user5 = findUser(5).orElse("Guest");
        System.out.println(user5);  // Guest

        // 2. Get uppercase name or throw
        String upper = findUser(2)
            .map(String::toUpperCase)
            .orElseThrow(() -> new RuntimeException("Not found"));
        System.out.println(upper);  // BOB

        // 3. Print only if present
        findUser(3).ifPresent(u -> System.out.println("Found: " + u));

        // 4. Filter — only if name longer than 3
        findUser(1)
            .filter(name -> name.length() > 3)
            .ifPresent(System.out::println);  // Alice (5 chars)
    }
}
```

---

## Key Takeaways
- `Optional.ofNullable()` for values that might be null; `Optional.of()` only when sure
- `orElse()` for cheap defaults; `orElseGet()` for expensive/lazy defaults
- `orElseThrow()` for service layer "not found" exceptions
- `map()` transforms value safely; `flatMap()` for Optional-returning methods
- `ifPresent()` runs action only when value exists
- Return `Optional<T>` from methods; don't use as field type
