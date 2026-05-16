# Day 20 — SOLID: Liskov Substitution & Interface Segregation
**Phase 8 | Time: 30–45 mins**

---

## L — Liskov Substitution Principle (LSP)

**If S is a subtype of T, then objects of type T can be replaced with objects of type S without breaking the program.**

In simple terms: **A subclass must be usable wherever its parent class is expected, without causing incorrect behavior.**

### The Classic Violation — Rectangle/Square

```java
class Rectangle {
    protected int width;
    protected int height;

    public void setWidth(int w)  { this.width = w; }
    public void setHeight(int h) { this.height = h; }
    public int area() { return width * height; }
}

class Square extends Rectangle {
    @Override
    public void setWidth(int w) {
        this.width = w;
        this.height = w;  // square: both sides must be equal
    }

    @Override
    public void setHeight(int h) {
        this.height = h;
        this.width = h;
    }
}

// This code works fine with Rectangle
static void resize(Rectangle rect) {
    rect.setWidth(5);
    rect.setHeight(10);
    System.out.println(rect.area());  // expect 50
}

resize(new Rectangle());  // 50 ✓
resize(new Square());     // 25 ✗  — setting height to 10 also changed width to 10
                          // Expected 50, got 100... then 10*10=100? No...
                          // setWidth(5) → both become 5 (area=25)
                          // setHeight(10) → both become 10 (area=100, not 50)
// LSP VIOLATED — Square breaks the resize() contract
```

### Fix: Don't Force the Inheritance

```java
interface Shape {
    int area();
}

class Rectangle implements Shape {
    private int width, height;
    Rectangle(int w, int h) { width = w; height = h; }
    public int area() { return width * height; }
}

class Square implements Shape {
    private int side;
    Square(int s) { side = s; }
    public int area() { return side * side; }
}

// Now both work correctly — no forced inheritance relationship
```

### Practical LSP — Business Logic

```java
abstract class Employee {
    abstract double calculateBonus();
}

class FullTimeEmployee extends Employee {
    double salary;
    FullTimeEmployee(double salary) { this.salary = salary; }

    @Override
    double calculateBonus() { return salary * 0.10; }
}

class ContractEmployee extends Employee {
    // Contract employees don't get bonuses — DON'T throw UnsupportedOperationException!
    @Override
    double calculateBonus() { return 0.0; }  // returns 0, doesn't break callers
}

// Safe — any Employee works here
List<Employee> employees = Arrays.asList(
    new FullTimeEmployee(80000),
    new ContractEmployee()
);

double totalBonus = employees.stream()
    .mapToDouble(Employee::calculateBonus)  // works for all subtypes
    .sum();
```

**Red flags for LSP violations:**
- Subclass throws `UnsupportedOperationException` for an inherited method
- Subclass weakens preconditions or strengthens postconditions
- Subclass overrides a method to do nothing or return dummy values

---

### LSP in Spring Boot

```java
// Spring injects any Repository implementation — they must all honor the contract
interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}

// Spring Data generates the real implementation
// You could write a test implementation too — it must behave the same way
class InMemoryUserRepository implements UserRepository {
    // must correctly implement findByEmail — LSP
}
```

---

## I — Interface Segregation Principle (ISP)

**Clients should not be forced to depend on methods they don't use.**

Prefer many small, focused interfaces over one large, "fat" interface.

### Violation:

```java
// FAT interface — every implementor must provide all methods
interface Worker {
    void work();
    void eat();
    void sleep();
    void attendMeeting();
    void writeCode();
    void reviewCode();
}

// Robot doesn't eat or sleep — forced to implement methods it doesn't need
class RobotWorker implements Worker {
    public void work()          { /* works fine */ }
    public void eat()           { throw new UnsupportedOperationException(); } // BAD!
    public void sleep()         { throw new UnsupportedOperationException(); }
    public void attendMeeting() { /* ok */ }
    public void writeCode()     { /* ok */ }
    public void reviewCode()    { /* ok */ }
}
```

### Fixed:

```java
// Segregated interfaces — each focused on one concern
interface Workable   { void work(); }
interface Eatable    { void eat(); }
interface Sleepable  { void sleep(); }
interface Meetable   { void attendMeeting(); }
interface Codeable   { void writeCode(); void reviewCode(); }

// Human worker implements all that apply
class HumanWorker implements Workable, Eatable, Sleepable, Meetable, Codeable {
    public void work()          { System.out.println("Working..."); }
    public void eat()           { System.out.println("Eating..."); }
    public void sleep()         { System.out.println("Sleeping..."); }
    public void attendMeeting() { System.out.println("In meeting..."); }
    public void writeCode()     { System.out.println("Coding..."); }
    public void reviewCode()    { System.out.println("Reviewing..."); }
}

// Robot only implements what it actually does
class RobotWorker implements Workable, Meetable, Codeable {
    public void work()          { System.out.println("Robot working..."); }
    public void attendMeeting() { System.out.println("Robot in meeting..."); }
    public void writeCode()     { System.out.println("Robot coding..."); }
    public void reviewCode()    { System.out.println("Robot reviewing..."); }
}
```

---

### Real-world ISP Example

```java
// BAD — fat repository interface
interface UserRepository {
    User findById(Long id);
    User save(User user);
    void delete(Long id);
    List<User> findAll();
    List<User> findByDepartment(String dept);
    List<User> findByAgeRange(int min, int max);
    User findByEmail(String email);
    List<User> search(String keyword);
    void batchImport(List<User> users);
    void exportToCsv(String filePath);  // DB layer exporting CSV? wrong!
}

// GOOD — segregated
interface UserReader {
    Optional<User> findById(Long id);
    Optional<User> findByEmail(String email);
    List<User> findAll();
}

interface UserWriter {
    User save(User user);
    void delete(Long id);
}

interface UserSearch {
    List<User> findByDepartment(String dept);
    List<User> search(String keyword);
}

// Standard JPA repository uses this well
// JpaRepository extends CrudRepository, PagingAndSortingRepository, QueryByExampleExecutor
// — layered, focused interfaces
```

---

### ISP in Spring Boot

Spring Data's repository hierarchy IS ISP in action:

```
Repository<T, ID>          ← marker interface
  └── CrudRepository        ← save, findById, delete, findAll
        └── PagingAndSortingRepository  ← + paging/sorting
              └── JpaRepository        ← + flush, saveAll, etc.
```

You extend only what you need:
```java
// Only need read ops?
interface UserReadRepository extends CrudRepository<User, Long> { }

// Need everything?
interface UserRepository extends JpaRepository<User, Long> { }
```

---

## Today's Practice (10 mins)

Identify what's wrong and fix it:

```java
interface Printer {
    void print(String doc);
    void scan(String doc);
    void fax(String doc);
    void email(String doc);
}

// BasicPrinter can only print — forced to implement everything
class BasicPrinter implements Printer {
    public void print(String doc) { System.out.println("Printing: " + doc); }
    public void scan(String doc)  { throw new UnsupportedOperationException(); }
    public void fax(String doc)   { throw new UnsupportedOperationException(); }
    public void email(String doc) { throw new UnsupportedOperationException(); }
}
```

**Your fix:**
```java
interface Printable  { void print(String doc); }
interface Scannable  { void scan(String doc); }
interface Faxable    { void fax(String doc); }
interface Emailable  { void email(String doc); }

class BasicPrinter implements Printable {
    public void print(String doc) { System.out.println("Printing: " + doc); }
}

class AllInOnePrinter implements Printable, Scannable, Faxable, Emailable {
    public void print(String doc)  { /* ... */ }
    public void scan(String doc)   { /* ... */ }
    public void fax(String doc)    { /* ... */ }
    public void email(String doc)  { /* ... */ }
}
```

---

## Key Takeaways
- **LSP:** Subclasses must behave correctly wherever the parent is expected — no `UnsupportedOperationException` in overrides
- **ISP:** Split fat interfaces into focused ones — no class should implement methods it doesn't need
- LSP red flag: subclass throws exception for inherited method
- ISP red flag: class has empty or exception-throwing implementations
- Both Spring Data repositories and Spring Security follow these principles by design
