# Day 19 — SOLID: Single Responsibility & Open/Closed Principles
**Phase 8 | Time: 30–45 mins**

---

## What is SOLID?

SOLID is 5 design principles for writing maintainable, extensible, and clean code.

| Letter | Principle | One-liner |
|--------|-----------|-----------|
| **S** | Single Responsibility | One class, one reason to change |
| **O** | Open/Closed | Open to extend, closed to modify |
| **L** | Liskov Substitution | Subclasses must work where parents are used |
| **I** | Interface Segregation | Many small interfaces > one fat interface |
| **D** | Dependency Inversion | Depend on abstractions, not concretions |

---

## S — Single Responsibility Principle (SRP)

**A class should have only ONE reason to change.**

If a class does two different things, any change to either thing forces you to touch the class — risky.

### Violation:

```java
// BAD — UserManager does too many things
class UserManager {
    public User createUser(String name, String email) { /* ... */ }
    public void sendWelcomeEmail(User user) { /* email logic */ }
    public void saveToDatabase(User user) { /* DB logic */ }
    public String exportToCsv(List<User> users) { /* CSV logic */ }
    public void logAction(String action) { /* logging */ }
}
// If email template changes → modify this class
// If DB schema changes → modify this class
// If CSV format changes → modify this class
// Every team touches this class — merge conflicts, risk
```

### Fixed:

```java
// GOOD — each class has one responsibility
class UserService {
    private UserRepository repository;
    private EmailService emailService;

    public User createUser(String name, String email) {
        User user = new User(name, email);
        repository.save(user);
        emailService.sendWelcome(user);
        return user;
    }
}

class UserRepository {
    public void save(User user) { /* only DB logic */ }
    public Optional<User> findById(Long id) { /* only DB logic */ }
}

class EmailService {
    public void sendWelcome(User user) { /* only email logic */ }
}

class UserCsvExporter {
    public String export(List<User> users) { /* only CSV logic */ }
}
```

**How to check:** Ask "What would cause this class to change?" If there are multiple answers, split it.

---

### SRP in Spring Boot

Spring's layer architecture IS SRP:
```
Controller  — handles HTTP, request/response parsing
Service     — business logic
Repository  — data access
DTO         — data transfer shape
Mapper      — converts between layers
```

```java
@RestController                  // only HTTP concerns
public class UserController { ... }

@Service                         // only business logic
public class UserService { ... }

@Repository                      // only data access
public interface UserRepository extends JpaRepository<User, Long> { }
```

---

## O — Open/Closed Principle (OCP)

**Software entities should be open for extension but closed for modification.**

You should be able to add new behavior WITHOUT changing existing code.
Use **abstraction** and **polymorphism**.

### Violation:

```java
// BAD — every new payment type requires modifying this class
class PaymentProcessor {
    public void processPayment(String type, double amount) {
        if (type.equals("CREDIT_CARD")) {
            // credit card logic
        } else if (type.equals("PAYPAL")) {
            // paypal logic
        } else if (type.equals("BITCOIN")) {
            // bitcoin logic — added later, required modifying existing code
        }
        // adding CRYPTO next requires modifying this again — OCP violation
    }
}
```

### Fixed:

```java
// GOOD — add new payment types by adding new classes, not modifying existing

interface PaymentMethod {
    void pay(double amount);
}

class CreditCardPayment implements PaymentMethod {
    @Override
    public void pay(double amount) {
        System.out.println("Paying " + amount + " via Credit Card");
    }
}

class PayPalPayment implements PaymentMethod {
    @Override
    public void pay(double amount) {
        System.out.println("Paying " + amount + " via PayPal");
    }
}

class BitcoinPayment implements PaymentMethod {
    @Override
    public void pay(double amount) {
        System.out.println("Paying " + amount + " via Bitcoin");
    }
}

// PaymentProcessor never needs to change when adding new payment types
class PaymentProcessor {
    public void processPayment(PaymentMethod method, double amount) {
        method.pay(amount);  // works with ANY implementation
    }
}

// Usage
PaymentProcessor processor = new PaymentProcessor();
processor.processPayment(new CreditCardPayment(), 100.0);
processor.processPayment(new PayPalPayment(), 200.0);
processor.processPayment(new BitcoinPayment(), 50.0);

// Adding CryptoPayment? Create new class — existing code unchanged!
```

### OCP with Strategy Pattern

```java
// Discount calculation — closed to modification, open to extension
interface DiscountStrategy {
    double apply(double price);
}

class NoDiscount implements DiscountStrategy {
    public double apply(double price) { return price; }
}

class TenPercentDiscount implements DiscountStrategy {
    public double apply(double price) { return price * 0.90; }
}

class SeasonalDiscount implements DiscountStrategy {
    private double rate;
    SeasonalDiscount(double rate) { this.rate = rate; }
    public double apply(double price) { return price * (1 - rate); }
}

class OrderService {
    public double calculateFinal(double price, DiscountStrategy discount) {
        return discount.apply(price);   // works with any DiscountStrategy
    }
}
```

---

### OCP in Spring Boot

```java
// Spring's DI makes OCP easy
@Service
public class NotificationService {
    private final MessageSender sender;  // depends on abstraction

    public NotificationService(MessageSender sender) {
        this.sender = sender;
    }

    public void notify(String msg) {
        sender.send(msg);  // works for email, SMS, Slack, etc.
    }
}

interface MessageSender {
    void send(String message);
}

@Component
class EmailSender implements MessageSender {
    public void send(String msg) { /* send email */ }
}

// To add Slack notifications — create SlackSender, no changes to NotificationService!
@Component
class SlackSender implements MessageSender {
    public void send(String msg) { /* send to Slack */ }
}
```

---

## Today's Practice (10 mins)

**Identify violations and refactor:**

```java
// This class violates both SRP and OCP — refactor it
class ReportGenerator {
    public String generate(String format, List<String> data) {
        if (format.equals("PDF")) {
            return "PDF: " + String.join(",", data);
        } else if (format.equals("HTML")) {
            return "<ul>" + data.stream()
                .map(d -> "<li>" + d + "</li>")
                .collect(Collectors.joining()) + "</ul>";
        } else if (format.equals("CSV")) {
            return String.join(",", data);
        }
        throw new IllegalArgumentException("Unknown format: " + format);
    }
}
```

**Your task:** Create a `ReportFormatter` interface, then `PdfFormatter`, `HtmlFormatter`, `CsvFormatter` classes. Keep `ReportGenerator` closed to modification.

---

## Key Takeaways
- **SRP:** One class = one job. If changing one thing forces touching unrelated logic, split the class.
- **OCP:** Add via new classes (extension), not by editing existing ones (modification). Use interfaces.
- Both principles work together with Spring's dependency injection
- Ask: "If this feature changes, what else must I modify?" Minimize that answer.
