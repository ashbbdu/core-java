# Day 30 — Annotations & Reflection Basics
**Phase 10 — Spring Boot Bridge | Time: 30–45 mins**

---

## Why This Matters

Spring Boot works almost entirely through **annotations** processed via **reflection**. Understanding how this works demystifies Spring:

- How does `@Autowired` know where to inject?
- How does `@GetMapping("/users")` map a URL to a method?
- How does `@Transactional` wrap a method in a transaction?

**Answer:** Reflection reads annotations at runtime, then takes action.

---

## Part 1: Annotations

An annotation is metadata attached to code — it doesn't do anything by itself. The framework reads it and acts on it.

---

## 1. Built-in Java Annotations

```java
@Override          // tells compiler this overrides a parent method
@Deprecated        // marks method as outdated — compiler warns callers
@SuppressWarnings  // suppresses specific compiler warnings
@FunctionalInterface // verifies interface has exactly one abstract method

public class Animal {
    @Deprecated
    public void oldMethod() { }

    @Override
    public String toString() { return "Animal"; }
}
```

---

## 2. Custom Annotations

```java
import java.lang.annotation.*;

// Define an annotation
@Target(ElementType.METHOD)        // where can it be applied?
@Retention(RetentionPolicy.RUNTIME) // when is it available?
public @interface Loggable {
    String value() default "INFO";  // optional parameter with default
}
```

### @Target — Where the annotation can be applied

```java
ElementType.TYPE       // class, interface, enum
ElementType.METHOD     // methods
ElementType.FIELD      // instance variables
ElementType.PARAMETER  // method parameters
ElementType.CONSTRUCTOR // constructors
```

### @Retention — How long annotation info is kept

```java
RetentionPolicy.SOURCE   // only in source code (e.g., @Override)
RetentionPolicy.CLASS    // in .class file but not at runtime (default)
RetentionPolicy.RUNTIME  // available at runtime via reflection (most important for frameworks)
```

### Annotations on a Class (like Spring uses)

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface RestController {
    String value() default "";  // optional path prefix
}

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface GetMapping {
    String value();  // required — the URL path
}

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Inject {
    // marker — no parameters
}
```

---

## Part 2: Reflection

**Reflection** = inspecting and manipulating classes, methods, fields at runtime.

`java.lang.reflect.*`

---

## 3. Getting Class Information

```java
// Three ways to get a Class object
Class<?> c1 = String.class;                         // from class literal
Class<?> c2 = "hello".getClass();                   // from instance
Class<?> c3 = Class.forName("java.lang.String");    // from fully-qualified name (can throw)

// Class info
System.out.println(c1.getName());         // java.lang.String
System.out.println(c1.getSimpleName());   // String
System.out.println(c1.getPackage());      // package java.lang
System.out.println(c1.isInterface());     // false
System.out.println(c1.getSuperclass());   // class java.lang.Object
```

---

## 4. Inspecting Methods

```java
class UserService {
    public void createUser(String name) { }
    private void deleteUser(Long id) { }
    public String findByEmail(String email) { return email; }
}

Class<?> clazz = UserService.class;

// Get all public methods (including inherited)
Method[] publicMethods = clazz.getMethods();

// Get all declared methods (including private, but not inherited)
Method[] allMethods = clazz.getDeclaredMethods();

for (Method m : allMethods) {
    System.out.println(m.getName() + " — return: " + m.getReturnType().getSimpleName());
    System.out.println("  params: " + Arrays.toString(m.getParameterTypes()));
}
```

---

## 5. Invoking Methods via Reflection

```java
class Calculator {
    public int add(int a, int b) { return a + b; }
    private int secret() { return 42; }
}

Calculator calc = new Calculator();

// Public method invocation
Method addMethod = Calculator.class.getMethod("add", int.class, int.class);
int result = (int) addMethod.invoke(calc, 3, 4);
System.out.println(result);  // 7

// Private method — must setAccessible(true)
Method secretMethod = Calculator.class.getDeclaredMethod("secret");
secretMethod.setAccessible(true);  // bypass access control
int secret = (int) secretMethod.invoke(calc);
System.out.println(secret);  // 42
```

---

## 6. Reading Annotations at Runtime

This is the core of how Spring works:

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@interface Log {
    String level() default "INFO";
}

class MyService {
    @Log(level = "DEBUG")
    public void processOrder() { System.out.println("Processing..."); }

    @Log
    public void createUser() { System.out.println("Creating..."); }

    public void deleteUser() { System.out.println("Deleting..."); }  // no annotation
}

// Framework reads annotations and acts on them
class LoggingFramework {
    public static void process(Object obj) throws Exception {
        Class<?> clazz = obj.getClass();

        for (Method method : clazz.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Log.class)) {
                Log log = method.getAnnotation(Log.class);
                System.out.println("[" + log.level() + "] Calling: " + method.getName());
                method.invoke(obj);
            }
        }
    }
}

// Run
LoggingFramework.process(new MyService());
// [DEBUG] Calling: processOrder
// Processing...
// [INFO] Calling: createUser
// Creating...
// (deleteUser not called — no @Log)
```

---

## 7. Simple DI Framework (Mini Spring)

Putting it all together — a minimal DI framework using annotations + reflection:

```java
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface Inject { }

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@interface Component { }

@Component class EmailService {
    public void send(String msg) { System.out.println("Email: " + msg); }
}

@Component class UserService {
    @Inject
    private EmailService emailService;

    public void createUser(String name) {
        emailService.send("Welcome, " + name);
    }
}

class MiniContainer {
    private Map<Class<?>, Object> beans = new HashMap<>();

    public <T> T getBean(Class<T> clazz) throws Exception {
        if (beans.containsKey(clazz)) return clazz.cast(beans.get(clazz));

        // Create instance
        T instance = clazz.getDeclaredConstructor().newInstance();
        beans.put(clazz, instance);

        // Inject @Inject fields
        for (Field field : clazz.getDeclaredFields()) {
            if (field.isAnnotationPresent(Inject.class)) {
                field.setAccessible(true);
                Object dependency = getBean(field.getType());  // recursive
                field.set(instance, dependency);
            }
        }
        return instance;
    }
}

// Test
MiniContainer container = new MiniContainer();
UserService service = container.getBean(UserService.class);
service.createUser("Alice");
// Email: Welcome, Alice
```

This is exactly how Spring's `@Autowired` works internally!

---

## 8. Spring Boot's Use of Reflection

| Spring Annotation | How Reflection is Used |
|-------------------|----------------------|
| `@Autowired` | Reflection finds fields/constructors, injects dependencies |
| `@GetMapping` | Reflection reads URL pattern, maps to method |
| `@Transactional` | Reflection creates proxy, wraps method with transaction |
| `@Valid` | Reflection reads constraint annotations on fields |
| `@JsonProperty` | Jackson reads annotation to rename fields during serialization |

---

## Today's Practice (10 mins)

```java
// Create a @Validate annotation and use reflection to validate an object's fields

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface NotEmpty {
    String message() default "Field cannot be empty";
}

class RegistrationForm {
    @NotEmpty(message = "Name is required")
    private String name;

    @NotEmpty(message = "Email is required")
    private String email;

    private String phone;  // optional — no annotation

    RegistrationForm(String name, String email, String phone) {
        this.name = name; this.email = email; this.phone = phone;
    }
}

class Validator {
    public static List<String> validate(Object obj) throws Exception {
        List<String> errors = new ArrayList<>();
        for (Field field : obj.getClass().getDeclaredFields()) {
            if (field.isAnnotationPresent(NotEmpty.class)) {
                field.setAccessible(true);
                Object value = field.get(obj);
                if (value == null || value.toString().isBlank()) {
                    errors.add(field.getAnnotation(NotEmpty.class).message());
                }
            }
        }
        return errors;
    }
}

// Test
List<String> errors = Validator.validate(new RegistrationForm("", "alice@test.com", null));
System.out.println(errors);  // [Name is required]
```

---

## Key Takeaways
- Annotations = metadata; they do nothing until something reads them via reflection
- `@Retention(RUNTIME)` = annotation visible at runtime (required for frameworks)
- `Class.getDeclaredMethods()` — all methods; `.getDeclaredFields()` — all fields
- `isAnnotationPresent()` + `getAnnotation()` — check and read annotations
- `setAccessible(true)` — access private members
- Spring uses this pattern for `@Autowired`, `@GetMapping`, `@Transactional`, etc.
