# Day 4 — Lambda Expressions
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## Why Lambdas?

Before Java 8, to pass behavior you had to write anonymous classes:

```java
// Before Java 8 — verbose anonymous class
Runnable r = new Runnable() {
    @Override
    public void run() {
        System.out.println("Running!");
    }
};

// Java 8 Lambda — concise
Runnable r = () -> System.out.println("Running!");
```

Lambda = a short block of code that can be passed around like a value.

---

## 1. Lambda Syntax

```
(parameters) -> expression
(parameters) -> { statements; }
```

### No parameters
```java
() -> System.out.println("Hello")
() -> { System.out.println("Hello"); System.out.println("World"); }
```

### One parameter (parentheses optional)
```java
name -> System.out.println("Hello " + name)
(name) -> System.out.println("Hello " + name)
```

### Multiple parameters
```java
(a, b) -> a + b
(a, b) -> { return a + b; }   // braces need explicit return
```

### With return type (inferred)
```java
(int a, int b) -> a + b        // returns int, inferred
(String s) -> s.toUpperCase()  // returns String, inferred
```

---

## 2. Functional Interface — The Foundation of Lambdas

A lambda can only be used where a **functional interface** is expected.

A functional interface = interface with **exactly one abstract method**.

```java
@FunctionalInterface
public interface Greeting {
    void greet(String name);  // single abstract method
}

// Use lambda to implement it
Greeting g = name -> System.out.println("Hello, " + name);
g.greet("Ashish");  // Hello, Ashish
```

The `@FunctionalInterface` annotation is optional but recommended — it makes the compiler verify you have exactly one abstract method.

---

## 3. Lambdas with Existing Interfaces

Java's standard library has many functional interfaces you can use with lambdas immediately:

### Runnable (no parameters, no return)
```java
Runnable task = () -> System.out.println("Task running");
new Thread(task).start();

// inline
new Thread(() -> System.out.println("Task running")).start();
```

### Comparator (compare two objects)
```java
List<String> names = Arrays.asList("Charlie", "Alice", "Bob");

// Old way
Collections.sort(names, new Comparator<String>() {
    @Override
    public int compare(String a, String b) {
        return a.compareTo(b);
    }
});

// Lambda way
Collections.sort(names, (a, b) -> a.compareTo(b));

// Even shorter with method reference
names.sort(String::compareTo);

System.out.println(names);  // [Alice, Bob, Charlie]
```

---

## 4. Method References

A shortcut for lambdas that just call a method:

```java
// Lambda → Method Reference
name -> System.out.println(name)   →   System.out::println
s -> s.toUpperCase()               →   String::toUpperCase
() -> new ArrayList<>()            →   ArrayList::new
```

### Four types

```java
// 1. Static method reference
Function<String, Integer> parser = Integer::parseInt;
// same as: s -> Integer.parseInt(s)

// 2. Instance method reference on a specific instance
String prefix = "Hello ";
Function<String, String> greet = prefix::concat;
// same as: s -> prefix.concat(s)

// 3. Instance method reference on arbitrary instance
Function<String, String> upper = String::toUpperCase;
// same as: s -> s.toUpperCase()

// 4. Constructor reference
Supplier<ArrayList<String>> listFactory = ArrayList::new;
// same as: () -> new ArrayList<>()
```

---

## 5. Variable Capture (Closures)

Lambdas can use variables from the surrounding scope, but those variables must be **effectively final** (not modified after assignment):

```java
String greeting = "Hello";  // effectively final
Runnable r = () -> System.out.println(greeting + " World");  // OK

greeting = "Hi";  // ERROR — would break the lambda
```

```java
// Instance variables and static variables can be modified
int[] count = {0};  // trick to use mutable counter
Runnable increment = () -> count[0]++;  // OK — array reference is final, not contents
```

---

## 6. Lambdas Everywhere — Common Patterns

```java
List<String> names = Arrays.asList("Alice", "Bob", "Charlie", "Dave");

// Iterate with lambda
names.forEach(name -> System.out.println(name));
names.forEach(System.out::println);  // method reference

// Sort
names.sort((a, b) -> a.length() - b.length());  // by length

// Filter and print
names.stream()
     .filter(name -> name.startsWith("A"))
     .forEach(System.out::println);
```

---

## Today's Practice (10 mins)

**Exercise 1:** Create a functional interface `MathOperation` with method `operate(int a, int b)` returning int. Write lambdas for add, subtract, multiply.

```java
@FunctionalInterface
interface MathOperation {
    int operate(int a, int b);
}

public class LambdaDemo {
    public static void main(String[] args) {
        MathOperation add      = (a, b) -> a + b;
        MathOperation subtract = (a, b) -> a - b;
        MathOperation multiply = (a, b) -> a * b;

        System.out.println("Add: " + add.operate(5, 3));       // 8
        System.out.println("Subtract: " + subtract.operate(5, 3)); // 2
        System.out.println("Multiply: " + multiply.operate(5, 3)); // 15
    }
}
```

**Exercise 2:** Sort a list of integers in descending order using a lambda.

```java
List<Integer> numbers = Arrays.asList(3, 1, 4, 1, 5, 9, 2, 6);
numbers.sort((a, b) -> b - a);  // descending
System.out.println(numbers);    // [9, 6, 5, 4, 3, 2, 1, 1]
```

---

## Spring Boot Connection
- `@Bean` factory methods use lambdas for configuration
- `SecurityFilterChain` configuration uses lambda DSL
- Spring Data `Specification<T>` uses lambdas for dynamic queries
- `RestTemplate` / `WebClient` callbacks use lambdas
- `@Async` tasks are often expressed as lambdas

```java
// Spring Security (Java DSL — lambdas)
http.authorizeHttpRequests(auth ->
    auth.requestMatchers("/admin/**").hasRole("ADMIN")
        .anyRequest().authenticated()
);
```

---

## Key Takeaways
- Lambda = anonymous function, shorter syntax for single-method implementations
- Requires a functional interface (one abstract method)
- Syntax: `(params) -> expression` or `(params) -> { body; }`
- Method references are even shorter lambdas that call existing methods
- Captured variables must be effectively final
