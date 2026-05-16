# Day 22 — Design Patterns: Singleton & Factory
**Phase 8 | Time: 30–45 mins**

---

## What are Design Patterns?

Proven solutions to recurring design problems. They're not code libraries — they're templates.

**Three categories:**
- **Creational** — how objects are created (Singleton, Factory, Builder)
- **Structural** — how classes/objects are composed
- **Behavioral** — how objects communicate (Strategy, Observer)

---

## 1. Singleton Pattern

**Ensure a class has only ONE instance, and provide a global access point to it.**

Use when: exactly one object must coordinate actions — logger, config, connection pool, thread pool.

### Basic Singleton (Eager Initialization)

```java
public class AppConfig {
    // instance created when class loads — always exists
    private static final AppConfig INSTANCE = new AppConfig();

    private String dbUrl = "jdbc:mysql://localhost:3306/mydb";
    private int maxConnections = 10;

    private AppConfig() { }  // private constructor — prevents external instantiation

    public static AppConfig getInstance() {
        return INSTANCE;
    }

    public String getDbUrl() { return dbUrl; }
    public int getMaxConnections() { return maxConnections; }
}

// Usage
AppConfig config = AppConfig.getInstance();
System.out.println(config.getDbUrl());
```

### Thread-Safe Singleton (Lazy Initialization)

```java
public class DatabaseConnection {
    private static volatile DatabaseConnection instance;  // volatile for visibility

    private DatabaseConnection() {
        System.out.println("Creating DB connection...");
    }

    public static DatabaseConnection getInstance() {
        if (instance == null) {                // first check (no lock)
            synchronized (DatabaseConnection.class) {
                if (instance == null) {        // second check (with lock)
                    instance = new DatabaseConnection();
                }
            }
        }
        return instance;
    }

    public void query(String sql) {
        System.out.println("Executing: " + sql);
    }
}
```

This is the **double-checked locking** pattern.

### Best Modern Singleton — Enum (Bulletproof)

```java
public enum AppLogger {
    INSTANCE;

    public void log(String message) {
        System.out.println("[LOG] " + message);
    }
}

// Usage
AppLogger.INSTANCE.log("Application started");

// Enum singletons are:
// - Thread-safe by default
// - Protected against reflection attacks
// - Serialization-safe
```

---

### Spring Boot = Singleton Container

Every Spring `@Component`, `@Service`, `@Repository`, `@Controller` is a **singleton by default**:

```java
@Service
public class UserService {
    // Spring creates exactly ONE instance of this bean
    // All controllers that inject UserService get the SAME object
}

// This is configurable:
@Service
@Scope("prototype")  // new instance per injection
public class UserService { }

@Service
@Scope("request")    // new instance per HTTP request
public class UserService { }
```

---

## 2. Factory Pattern

**Define an interface for creating an object, but let subclasses or a factory method decide which class to instantiate.**

Use when: you want to decouple object creation from usage.

### Simple Factory

```java
// Product interface
interface Shape {
    void draw();
    double area();
}

// Concrete products
class Circle implements Shape {
    private double radius;
    Circle(double radius) { this.radius = radius; }
    public void draw()    { System.out.println("Drawing Circle"); }
    public double area()  { return Math.PI * radius * radius; }
}

class Rectangle implements Shape {
    private double w, h;
    Rectangle(double w, double h) { this.w = w; this.h = h; }
    public void draw()    { System.out.println("Drawing Rectangle"); }
    public double area()  { return w * h; }
}

class Triangle implements Shape {
    private double base, height;
    Triangle(double base, double height) { this.base = base; this.height = height; }
    public void draw()    { System.out.println("Drawing Triangle"); }
    public double area()  { return 0.5 * base * height; }
}

// Factory — centralizes creation logic
class ShapeFactory {
    public static Shape create(String type, double... params) {
        switch (type.toUpperCase()) {
            case "CIRCLE":    return new Circle(params[0]);
            case "RECTANGLE": return new Rectangle(params[0], params[1]);
            case "TRIANGLE":  return new Triangle(params[0], params[1]);
            default:          throw new IllegalArgumentException("Unknown shape: " + type);
        }
    }
}

// Usage — caller doesn't know which class is created
Shape s1 = ShapeFactory.create("CIRCLE", 5.0);
Shape s2 = ShapeFactory.create("RECTANGLE", 4.0, 6.0);
s1.draw();
System.out.println(s1.area());  // 78.54
```

---

### Factory Method Pattern (OCP-compliant)

```java
// Abstract creator
abstract class NotificationFactory {
    // factory method — subclasses decide what to create
    public abstract Notification createNotification();

    // template method that uses the factory method
    public void sendNotification(String message) {
        Notification notification = createNotification();
        notification.send(message);
    }
}

// Concrete creators
class EmailNotificationFactory extends NotificationFactory {
    @Override
    public Notification createNotification() {
        return new EmailNotification();
    }
}

class SmsNotificationFactory extends NotificationFactory {
    @Override
    public Notification createNotification() {
        return new SmsNotification();
    }
}

// Usage
NotificationFactory factory = new EmailNotificationFactory();
factory.sendNotification("Hello!");  // creates EmailNotification internally
```

---

### Factory with Enum Registry (Practical Pattern)

```java
enum PaymentType { CREDIT_CARD, PAYPAL, CRYPTO }

class PaymentProcessorFactory {
    private static final Map<PaymentType, Supplier<PaymentProcessor>> registry = new HashMap<>();

    static {
        registry.put(PaymentType.CREDIT_CARD, CreditCardProcessor::new);
        registry.put(PaymentType.PAYPAL,      PayPalProcessor::new);
        registry.put(PaymentType.CRYPTO,      CryptoProcessor::new);
    }

    public static PaymentProcessor create(PaymentType type) {
        return registry.getOrDefault(type,
            () -> { throw new IllegalArgumentException("Unsupported: " + type); })
            .get();
    }
}

// Usage
PaymentProcessor processor = PaymentProcessorFactory.create(PaymentType.PAYPAL);
processor.process(100.0);
```

---

### Factory in Spring Boot

Spring's `@Bean` methods ARE factory methods:

```java
@Configuration
public class AppConfig {

    @Bean
    public RestTemplate restTemplate() {
        // factory method — Spring calls this to create the bean
        RestTemplate rt = new RestTemplate();
        rt.setInterceptors(List.of(new LoggingInterceptor()));
        return rt;
    }

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }
}
```

Spring also uses factory internally for `BeanFactory` — the core of its IoC container.

---

## Today's Practice (10 mins)

**Exercise 1:** Create a `VehicleFactory` that creates `Car`, `Truck`, or `Motorcycle` based on a string input. Each implements a `Vehicle` interface with `getType()` and `getFuelCapacity()` methods.

**Exercise 2:** What's the Singleton in a Spring Boot app? (Answer: every `@Service`, `@Repository`, etc.)

```java
interface Vehicle {
    String getType();
    int getFuelCapacity();
}

class Car implements Vehicle {
    public String getType() { return "Car"; }
    public int getFuelCapacity() { return 50; }
}

class Truck implements Vehicle {
    public String getType() { return "Truck"; }
    public int getFuelCapacity() { return 200; }
}

class Motorcycle implements Vehicle {
    public String getType() { return "Motorcycle"; }
    public int getFuelCapacity() { return 15; }
}

class VehicleFactory {
    public static Vehicle create(String type) {
        return switch (type.toUpperCase()) {
            case "CAR"        -> new Car();
            case "TRUCK"      -> new Truck();
            case "MOTORCYCLE" -> new Motorcycle();
            default           -> throw new IllegalArgumentException("Unknown: " + type);
        };
    }
}
```

---

## Key Takeaways
- **Singleton** = one instance globally; implement with enum for thread safety
- **Factory** = centralize and decouple object creation
- Spring beans ARE singletons managed by Spring's BeanFactory
- `@Bean` methods are factory methods
- Factory follows OCP — add new types by adding new classes, not modifying factory
