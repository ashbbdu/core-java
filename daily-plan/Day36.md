# Day 36 — OOP: Interfaces, Abstract Classes & Inheritance
**Supporting Topic | Time: 30–45 mins**

---

## Why OOP Today?

Spring Boot architecture is built on OOP. Understanding polymorphism, interfaces, and abstract classes is how Spring achieves its flexibility.

---

## 1. Interface — Contract for Behavior

An interface defines WHAT something must do, not HOW.

```java
interface Animal {
    // abstract by default
    void makeSound();
    void move();

    // default method (Java 8+) — has implementation
    default String describe() {
        return "I am an animal";
    }

    // static method (Java 8+)
    static Animal create(String type) {
        return switch (type) {
            case "DOG" -> new Dog();
            case "CAT" -> new Cat();
            default    -> throw new IllegalArgumentException(type);
        };
    }
}

class Dog implements Animal {
    public void makeSound() { System.out.println("Woof!"); }
    public void move()      { System.out.println("Runs on 4 legs"); }
}

class Cat implements Animal {
    public void makeSound() { System.out.println("Meow!"); }
    public void move()      { System.out.println("Slinks quietly"); }

    @Override
    public String describe() { return "I am a cat"; }  // override default
}
```

### Multiple Interface Implementation

```java
interface Flyable { void fly(); }
interface Swimmable { void swim(); }
interface Runnable  { void run(); }

class Duck implements Flyable, Swimmable, Runnable {
    public void fly()  { System.out.println("Duck flying"); }
    public void swim() { System.out.println("Duck swimming"); }
    public void run()  { System.out.println("Duck waddling"); }
}
```

---

## 2. Abstract Class — Partial Implementation

Abstract class = can't be instantiated; provides common state and behavior for subclasses.

```java
abstract class Shape {
    private String color;   // shared state

    Shape(String color) {
        this.color = color;
    }

    // abstract — subclasses MUST implement
    public abstract double area();
    public abstract double perimeter();

    // concrete — inherited as-is
    public String getColor() { return color; }

    public void describe() {
        System.out.printf("%s %s: area=%.2f, perimeter=%.2f%n",
            color, getClass().getSimpleName(), area(), perimeter());
    }
}

class Circle extends Shape {
    private double radius;

    Circle(String color, double radius) {
        super(color);   // call parent constructor
        this.radius = radius;
    }

    @Override
    public double area()      { return Math.PI * radius * radius; }
    @Override
    public double perimeter() { return 2 * Math.PI * radius; }
}

class Rectangle extends Shape {
    private double w, h;

    Rectangle(String color, double w, double h) {
        super(color);
        this.w = w; this.h = h;
    }

    @Override
    public double area()      { return w * h; }
    @Override
    public double perimeter() { return 2 * (w + h); }
}

// Usage
List<Shape> shapes = Arrays.asList(
    new Circle("red", 5.0),
    new Rectangle("blue", 4.0, 6.0)
);

shapes.forEach(Shape::describe);
// red Circle: area=78.54, perimeter=31.42
// blue Rectangle: area=24.00, perimeter=20.00
```

---

## 3. Interface vs Abstract Class

| | Interface | Abstract Class |
|--|-----------|----------------|
| State (fields) | No (only constants) | Yes |
| Multiple inheritance | Yes — class implements many | No — extends only one |
| Constructor | No | Yes |
| Use when | Defining capability/contract | Sharing implementation |
| All methods abstract? | Default: yes, but can have defaults | No — mix of abstract and concrete |
| Spring usage | `Repository`, `Service` interfaces | `AbstractApplicationContext` |

---

## 4. Polymorphism — Same Interface, Different Behavior

```java
// Runtime polymorphism — method call resolved at runtime
Animal animal = new Dog();
animal.makeSound();   // "Woof!" — Dog's implementation called

animal = new Cat();
animal.makeSound();   // "Meow!" — Cat's implementation called

// Works with any Animal subtype
static void processAnimal(Animal animal) {
    animal.makeSound();
    animal.move();
}

processAnimal(new Dog());   // Woof! / Runs on 4 legs
processAnimal(new Cat());   // Meow! / Slinks quietly
// processAnimal works for ANY Animal — never needs to change
```

---

## 5. Encapsulation — Protect State

```java
class BankAccount {
    private double balance;  // private — cannot access directly
    private List<String> transactions = new ArrayList<>();

    BankAccount(double initialBalance) {
        if (initialBalance < 0) throw new IllegalArgumentException("Balance cannot be negative");
        this.balance = initialBalance;
    }

    public void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        balance += amount;
        transactions.add("+ " + amount);
    }

    public void withdraw(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (amount > balance) throw new IllegalStateException("Insufficient funds");
        balance -= amount;
        transactions.add("- " + amount);
    }

    public double getBalance() { return balance; }  // read-only access
    public List<String> getTransactions() {
        return Collections.unmodifiableList(transactions);  // defensive copy
    }
}
```

---

## 6. Inheritance Best Practices

```java
// FAVOR composition over inheritance for flexible designs
// Instead of:
class LoggingService extends EmailService {  // FRAGILE!
    @Override
    public void send(String msg) {
        log(msg);
        super.send(msg);
    }
}

// Prefer:
class LoggingNotifier implements Notifier {
    private final Notifier delegate;  // composition

    LoggingNotifier(Notifier delegate) { this.delegate = delegate; }

    @Override
    public void send(String msg) {
        log(msg);
        delegate.send(msg);   // delegate to wrapped object
    }
}

// Usage — wrap any Notifier with logging
Notifier emailWithLogging = new LoggingNotifier(new EmailService());
Notifier smsWithLogging   = new LoggingNotifier(new SmsService());
```

This is the **Decorator Pattern** — wraps an object to add behavior.

---

## 7. OOP in Spring Boot Architecture

```java
// Interface (defines contract)
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}

// Abstract base (common logic for all services)
public abstract class BaseService<T, ID> {
    public T findOrThrow(ID id) {
        return findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Not found: " + id));
    }
    protected abstract Optional<T> findById(ID id);
}

// Concrete service
@Service
public class UserService extends BaseService<User, Long> {
    private final UserRepository repo;

    UserService(UserRepository repo) { this.repo = repo; }

    @Override
    protected Optional<User> findById(Long id) { return repo.findById(id); }

    public User getUser(Long id) { return findOrThrow(id); }
}
```

---

## Today's Practice (10 mins)

Implement a `Vehicle` hierarchy:

```java
abstract class Vehicle {
    protected String make;
    protected String model;
    protected int year;

    Vehicle(String make, String model, int year) {
        this.make = make; this.model = model; this.year = year;
    }

    public abstract double calculateFuelCost(double distanceKm);
    public abstract String getFuelType();

    public String toString() {
        return year + " " + make + " " + model + " (" + getFuelType() + ")";
    }
}

class PetrolCar extends Vehicle {
    private double fuelEfficiencyKmL;

    PetrolCar(String make, String model, int year, double kmPerLiter) {
        super(make, model, year);
        this.fuelEfficiencyKmL = kmPerLiter;
    }

    public double calculateFuelCost(double km) {
        double liters = km / fuelEfficiencyKmL;
        return liters * 100;  // Rs 100/liter
    }

    public String getFuelType() { return "Petrol"; }
}

class ElectricCar extends Vehicle {
    private double kWhPer100km;

    ElectricCar(String make, String model, int year, double kWhPer100km) {
        super(make, model, year);
        this.kWhPer100km = kWhPer100km;
    }

    public double calculateFuelCost(double km) {
        double kWh = (km / 100) * kWhPer100km;
        return kWh * 8;  // Rs 8/kWh
    }

    public String getFuelType() { return "Electric"; }
}

// Test
List<Vehicle> fleet = Arrays.asList(
    new PetrolCar("Toyota", "Camry", 2022, 15.0),
    new ElectricCar("Tesla", "Model 3", 2023, 15.0)
);

fleet.forEach(v -> System.out.printf("%s — 500km cost: Rs %.2f%n",
    v, v.calculateFuelCost(500)));
```

---

## Key Takeaways
- Interface = contract (what), no state; abstract class = partial impl (what + some how), has state
- Polymorphism = same call, different behavior based on runtime type
- Favor composition over inheritance for flexibility
- Encapsulation = private state + controlled public access
- Spring: interfaces for repository/service contracts; abstract classes for base implementations
