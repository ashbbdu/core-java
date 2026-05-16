# Day 21 — SOLID: Dependency Inversion Principle
**Phase 8 | Time: 30–45 mins**

---

## D — Dependency Inversion Principle (DIP)

Two rules:
1. **High-level modules should not depend on low-level modules. Both should depend on abstractions.**
2. **Abstractions should not depend on details. Details (implementations) should depend on abstractions.**

In plain English: **Code to interfaces, not concrete classes.**

---

## 1. Tight vs Loose Coupling

### Tight Coupling — Violation

```java
// EmailNotifier is a concrete class (low-level)
class EmailNotifier {
    public void sendEmail(String message) {
        System.out.println("Email: " + message);
    }
}

// OrderService directly creates and uses EmailNotifier (high-level depends on low-level)
class OrderService {
    private EmailNotifier emailNotifier = new EmailNotifier();  // HARDCODED!

    public void placeOrder(Order order) {
        // process order...
        emailNotifier.sendEmail("Order placed: " + order.getId());
    }
}
```

**Problems:**
- Cannot switch to SMS or Slack notification without modifying `OrderService`
- Cannot unit test `OrderService` without sending real emails
- High-level `OrderService` is coupled to low-level `EmailNotifier`

---

## 2. Fix — Depend on Abstraction

```java
// Abstraction (interface) — the "middle layer"
interface Notifier {
    void send(String message);
}

// Low-level details implement the abstraction
class EmailNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("Email: " + message);
    }
}

class SmsNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("SMS: " + message);
    }
}

class SlackNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("Slack: " + message);
    }
}

// High-level module depends on abstraction (Notifier), not concrete class
class OrderService {
    private final Notifier notifier;  // depends on interface

    // Dependency INJECTED from outside — not created inside
    public OrderService(Notifier notifier) {
        this.notifier = notifier;
    }

    public void placeOrder(Order order) {
        // process order...
        notifier.send("Order placed: " + order.getId());
    }
}

// Caller decides which notifier to use — no changes to OrderService!
OrderService emailService = new OrderService(new EmailNotifier());
OrderService smsService   = new OrderService(new SmsNotifier());
OrderService slackService = new OrderService(new SlackNotifier());
```

Now `OrderService` doesn't know or care how notifications are sent. It just calls `notifier.send()`.

---

## 3. Inversion of Control (IoC)

Traditional control flow: your code creates dependencies.
IoC: a container/framework creates and injects dependencies for you.

```java
// Traditional — YOU control creation
class UserService {
    private UserRepository repo = new MySqlUserRepository();  // you decide
}

// IoC — framework controls creation and injection
@Service
class UserService {
    private final UserRepository repo;

    @Autowired
    UserService(UserRepository repo) {  // Spring decides which impl to inject
        this.repo = repo;
    }
}
```

Spring's IoC container manages all bean creation and injection — it IS the DIP in action.

---

## 4. Constructor Injection vs Field Injection

```java
// BAD — field injection (hard to test, not recommended)
@Service
class UserService {
    @Autowired
    private UserRepository repository;  // Spring injects via reflection
}

// GOOD — constructor injection (explicit, testable, immutable)
@Service
class UserService {
    private final UserRepository repository;

    @Autowired  // optional in Spring — single constructor is auto-detected
    public UserService(UserRepository repository) {
        this.repository = repository;
    }
}
```

**Constructor injection benefits:**
- Dependencies are explicit — visible in the constructor signature
- `final` field = immutable after construction
- Easy to test — just pass a mock in the constructor
- Spring team recommends it

---

## 5. Multiple Implementations — Spring @Qualifier

```java
@Component("emailNotifier")
class EmailNotifier implements Notifier { ... }

@Component("smsNotifier")
class SmsNotifier implements Notifier { ... }

@Service
class AlertService {
    private final Notifier notifier;

    @Autowired
    AlertService(@Qualifier("smsNotifier") Notifier notifier) {
        this.notifier = notifier;
    }
}
```

---

## 6. Testing with DIP

DIP makes your code testable. You can inject a mock instead of a real dependency:

```java
// Without DIP — can't test without real email server
class OrderService {
    EmailNotifier emailNotifier = new EmailNotifier();  // hard to mock
}

// With DIP — inject a test double
class OrderServiceTest {
    @Test
    void testPlaceOrder() {
        // Create a simple test implementation
        Notifier testNotifier = message -> capturedMessages.add(message);

        OrderService service = new OrderService(testNotifier);
        service.placeOrder(new Order(1));

        assertTrue(capturedMessages.contains("Order placed: 1"));
        // No real email sent!
    }
}
```

---

## 7. Putting All 5 SOLID Principles Together

```java
// S — Single Responsibility: each class has one job
// O — Open/Closed: add new notifiers without changing OrderService
// L — Liskov: any Notifier implementation can replace another
// I — Interface Segregation: Notifier is focused (not a fat interface)
// D — Dependency Inversion: OrderService depends on Notifier interface

interface Notifier {
    void send(String message);
}

@Component
class EmailNotifier implements Notifier {
    public void send(String message) { /* email */ }
}

@Service
class OrderService {
    private final Notifier notifier;
    private final OrderRepository repo;

    OrderService(Notifier notifier, OrderRepository repo) {
        this.notifier = notifier;
        this.repo = repo;
    }

    public Order placeOrder(OrderRequest request) {
        Order order = new Order(request);
        repo.save(order);                    // repo has one job
        notifier.send("Order: " + order.getId()); // notifier has one job
        return order;
    }
}
```

---

## Today's Practice (10 mins)

Refactor this to follow DIP:

```java
// BEFORE — DIP violation
class DataProcessor {
    MySqlDatabase database = new MySqlDatabase();  // hardcoded concrete class
    ConsoleLogger logger   = new ConsoleLogger();  // hardcoded concrete class

    public void process(String data) {
        logger.log("Processing: " + data);
        database.save(data);
        logger.log("Saved successfully");
    }
}
```

**Your task — write interfaces `Database` and `Logger`, then refactor `DataProcessor` to use constructor injection.**

```java
// AFTER
interface Database { void save(String data); }
interface Logger   { void log(String message); }

class MySqlDatabase  implements Database { public void save(String d) { /* mysql */ } }
class ConsoleLogger  implements Logger   { public void log(String m)  { System.out.println(m); } }
class FileLogger     implements Logger   { public void log(String m)  { /* write to file */ } }

class DataProcessor {
    private final Database database;
    private final Logger logger;

    DataProcessor(Database database, Logger logger) {
        this.database = database;
        this.logger   = logger;
    }

    public void process(String data) {
        logger.log("Processing: " + data);
        database.save(data);
        logger.log("Saved successfully");
    }
}

// Usage
DataProcessor p = new DataProcessor(new MySqlDatabase(), new ConsoleLogger());
DataProcessor p2 = new DataProcessor(new MySqlDatabase(), new FileLogger());
```

---

## Key Takeaways
- DIP: High-level code depends on interfaces, not concrete classes
- IoC: Framework (Spring) creates and injects dependencies — you declare what you need
- Constructor injection > field injection: explicit, testable, immutable
- DIP makes code testable, swappable, and maintainable
- Spring's `@Autowired` IS dependency inversion in practice — this is why you use interfaces in Spring
