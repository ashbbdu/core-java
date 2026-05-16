# Day 29 — Dependency Injection & IoC Concept
**Phase 10 — Spring Boot Bridge | Time: 30–45 mins**

---

## This Is the Bridge Day

Today you'll understand the concepts that Spring Boot is built on. After this, Spring Boot will make immediate sense.

---

## 1. Tight Coupling

When one class directly creates another class inside it, they're **tightly coupled**.

```java
class MySqlDatabase {
    public void save(String data) {
        System.out.println("Saving to MySQL: " + data);
    }
}

class UserService {
    // TIGHT COUPLING — UserService creates MySqlDatabase itself
    private MySqlDatabase db = new MySqlDatabase();  // hardcoded!

    public void saveUser(String name) {
        db.save(name);
    }
}
```

**Problems:**
- Cannot switch to PostgreSQL without editing `UserService`
- Cannot test `UserService` in isolation (always needs MySQL)
- `UserService` violates DIP — depends on concrete class

---

## 2. Loose Coupling

Depend on an **abstraction** (interface), not a concrete class.

```java
// Step 1: Define abstraction
interface Database {
    void save(String data);
}

// Step 2: Concrete implementations
class MySqlDatabase implements Database {
    public void save(String data) {
        System.out.println("MySQL: " + data);
    }
}

class PostgresDatabase implements Database {
    public void save(String data) {
        System.out.println("PostgreSQL: " + data);
    }
}

class InMemoryDatabase implements Database {
    List<String> data = new ArrayList<>();
    public void save(String d) { data.add(d); }
}

// Step 3: UserService depends on interface
class UserService {
    private final Database db;  // type is interface, not concrete class

    UserService(Database db) {  // database INJECTED via constructor
        this.db = db;
    }

    public void saveUser(String name) {
        db.save(name);  // calls whatever implementation was injected
    }
}

// Caller decides which implementation to use
UserService mysqlService = new UserService(new MySqlDatabase());
UserService pgService    = new UserService(new PostgresDatabase());
UserService testService  = new UserService(new InMemoryDatabase());
```

---

## 3. Dependency Injection (DI) — What It Is

DI means: **provide (inject) the dependencies a class needs from the outside, rather than letting the class create them itself.**

Three ways to inject:

### Constructor Injection (Best — use this)
```java
class OrderService {
    private final UserRepository userRepo;
    private final EmailService emailService;

    // Dependencies injected via constructor — explicit, immutable, testable
    OrderService(UserRepository userRepo, EmailService emailService) {
        this.userRepo = userRepo;
        this.emailService = emailService;
    }
}

// Instantiation — you provide the dependencies
OrderService service = new OrderService(new JpaUserRepository(), new SmtpEmailService());
```

### Setter Injection (For optional dependencies)
```java
class ReportService {
    private NotificationService notifier;  // optional

    public void setNotifier(NotificationService notifier) {
        this.notifier = notifier;
    }
}

ReportService rs = new ReportService();
rs.setNotifier(new EmailNotificationService());  // optional, set separately
```

### Field Injection (Avoid — used by Spring but has downsides)
```java
class UserService {
    @Autowired
    private UserRepository repo;  // Spring injects via reflection
    // Hidden dependency — not visible in constructor
    // Cannot make it final
    // Hard to test without Spring context
}
```

---

## 4. Inversion of Control (IoC)

**Traditional control:** Your code creates its dependencies.  
**Inverted control:** A framework (the IoC container) creates and manages dependencies for you.

```java
// Without IoC — you control object creation
class App {
    public static void main(String[] args) {
        MySqlDatabase db = new MySqlDatabase();     // you create
        EmailService  email = new SmtpEmailService(); // you create
        UserService   service = new UserService(db, email); // you assemble
        service.run();
    }
}

// With IoC (Spring) — Spring controls object creation
@SpringBootApplication
class App {
    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
        // Spring reads your @Component, @Service, @Repository annotations
        // Creates all objects
        // Injects dependencies
        // You just receive fully-configured objects
    }
}
```

---

## 5. IoC Container — The DI Framework

An IoC container:
1. Scans for classes that need to be managed (beans)
2. Creates instances in the right order (respecting dependencies)
3. Injects each dependency
4. Manages lifecycle (init, destroy)

**Manual IoC container simulation:**

```java
class SimpleContainer {
    private Map<Class<?>, Object> beans = new HashMap<>();

    public <T> void register(Class<T> type, T instance) {
        beans.put(type, instance);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> type) {
        return (T) beans.get(type);
    }
}

// Usage
SimpleContainer container = new SimpleContainer();
container.register(Database.class, new MySqlDatabase());
container.register(EmailService.class, new SmtpEmailService());
container.register(UserService.class,
    new UserService(container.get(Database.class), container.get(EmailService.class)));

UserService service = container.get(UserService.class);
service.saveUser("Alice");
```

This is essentially what Spring's `ApplicationContext` does — but much more powerful.

---

## 6. Spring Boot DI in Practice

```java
// Spring does all the wiring automatically

@Repository
public class JpaUserRepository implements UserRepository {
    public Optional<User> findById(Long id) { /* JPA logic */ }
    public User save(User user) { /* JPA logic */ }
}

@Service
public class UserService {
    private final UserRepository userRepo;  // interface type
    private final EmailService emailService;

    // Spring sees: UserService needs UserRepository + EmailService
    // Spring finds: JpaUserRepository (implements UserRepository)
    //               SmtpEmailService (implements EmailService)
    // Spring injects them automatically
    @Autowired  // optional — Spring auto-detects single constructor
    public UserService(UserRepository userRepo, EmailService emailService) {
        this.userRepo = userRepo;
        this.emailService = emailService;
    }

    public UserDTO createUser(CreateUserRequest req) {
        User user = new User(req.getName(), req.getEmail());
        User saved = userRepo.save(user);
        emailService.sendWelcome(saved);
        return new UserDTO(saved);
    }
}

@RestController
@RequestMapping("/users")
public class UserController {
    private final UserService userService;

    // Spring injects UserService here
    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserDTO> create(@RequestBody CreateUserRequest req) {
        return ResponseEntity.ok(userService.createUser(req));
    }
}
```

---

## 7. Testing with DI

DI makes testing trivial — inject test doubles:

```java
@Test
void testCreateUser() {
    // Arrange: use test implementations (no Spring context needed)
    UserRepository mockRepo = new InMemoryUserRepository();
    EmailService   mockEmail = new NoOpEmailService();  // does nothing

    UserService service = new UserService(mockRepo, mockEmail);

    // Act
    UserDTO result = service.createUser(new CreateUserRequest("Alice", "alice@test.com"));

    // Assert
    assertNotNull(result);
    assertEquals("Alice", result.getName());
}
```

With Spring's `@SpringBootTest` and `@MockBean`, Spring injects mocks automatically.

---

## Today's Practice (10 mins)

Build the following WITHOUT Spring — just pure Java DI:

```java
// 1. Interface
interface PaymentGateway {
    boolean processPayment(double amount);
}

// 2. Implementations
class StripeGateway implements PaymentGateway {
    public boolean processPayment(double amount) {
        System.out.println("Stripe processed $" + amount);
        return true;
    }
}

class PayPalGateway implements PaymentGateway {
    public boolean processPayment(double amount) {
        System.out.println("PayPal processed $" + amount);
        return true;
    }
}

// 3. Service — depends on abstraction
class CheckoutService {
    private final PaymentGateway gateway;

    CheckoutService(PaymentGateway gateway) { this.gateway = gateway; }

    public void checkout(double amount) {
        if (gateway.processPayment(amount)) {
            System.out.println("Checkout successful: $" + amount);
        }
    }
}

// 4. Wire it all up (IoC)
public class App {
    public static void main(String[] args) {
        PaymentGateway gateway = new StripeGateway();  // decision made here, not in service
        CheckoutService service = new CheckoutService(gateway);
        service.checkout(99.99);
    }
}
```

---

## Key Takeaways
- **Tight coupling** = class creates its own dependencies (hardcoded)
- **Loose coupling** = class receives dependencies via interface
- **DI** = inject dependencies from outside (constructor/setter/field)
- **IoC** = framework creates and wires everything; you just declare what you need
- **Constructor injection** = best practice — explicit, immutable, testable
- Spring's `@Autowired` + `@Component`/`@Service`/`@Repository` IS DI + IoC in action
