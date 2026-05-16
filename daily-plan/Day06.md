# Day 6 — Functional Interfaces: Supplier & Function
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## 1. Supplier\<T\>

Supplies (produces) a value. Takes **no input**, returns a value.

```java
import java.util.function.Supplier;

Supplier<String>  greeting  = () -> "Hello, World!";
Supplier<Double>  random    = () -> Math.random();
Supplier<Integer> timestamp = () -> (int) System.currentTimeMillis();

System.out.println(greeting.get());   // Hello, World!
System.out.println(random.get());     // 0.73241...
```

### When to Use Supplier

**Lazy initialization** — only compute when needed:
```java
// Without Supplier — always computed
String value = expensiveComputation();  // runs even if not used

// With Supplier — computed only when .get() is called
Supplier<String> lazy = () -> expensiveComputation();
// ... other code ...
if (needsValue) {
    String value = lazy.get();  // computed only here
}
```

**Factory / Object creation:**
```java
Supplier<List<String>>   listFactory = ArrayList::new;
Supplier<HashMap<?,?>>   mapFactory  = HashMap::new;

List<String> list1 = listFactory.get();
List<String> list2 = listFactory.get();  // new instance each time
```

**orElseGet() with Supplier — key Optional pattern:**
```java
// orElse evaluates the fallback ALWAYS
User user = optional.orElse(createExpensiveDefaultUser());  // called even if present!

// orElseGet takes a Supplier — only evaluated if needed
User user = optional.orElseGet(() -> createExpensiveDefaultUser());  // lazy
```

---

## 2. Function\<T, R\>

Takes one input of type T, produces one output of type R. The main transformation interface.

```java
import java.util.function.Function;

Function<String, Integer>  strToInt    = s -> Integer.parseInt(s);
Function<String, String>   toUpper     = s -> s.toUpperCase();
Function<Integer, Boolean> isEven      = n -> n % 2 == 0;
Function<String, Integer>  nameToLen   = String::length;

System.out.println(strToInt.apply("42"));       // 42
System.out.println(toUpper.apply("hello"));     // HELLO
System.out.println(isEven.apply(6));            // true
System.out.println(nameToLen.apply("Alice"));   // 5
```

### Composing Functions

```java
Function<String, String> trim    = s -> s.trim();
Function<String, String> toUpper = s -> s.toUpperCase();
Function<String, Integer> length  = s -> s.length();

// andThen: trim → toUpper → length
Function<String, Integer> pipeline = trim.andThen(toUpper).andThen(length);
System.out.println(pipeline.apply("  hello  "));  // 5

// compose: opposite order (applied right to left)
// compose(f) means: f first, then this
Function<String, String> trimThenUpper = toUpper.compose(trim);
System.out.println(trimThenUpper.apply("  hello  "));  // HELLO
```

### Function.identity()

Returns a function that returns its input unchanged. Useful in stream operations.

```java
Function<String, String> identity = Function.identity();
System.out.println(identity.apply("test"));  // test

// Common in Collectors.toMap()
Map<String, String> map = names.stream()
    .collect(Collectors.toMap(Function.identity(), String::toUpperCase));
```

---

## 3. BiFunction\<T, U, R\>

Takes two inputs, produces one output:

```java
import java.util.function.BiFunction;

BiFunction<String, Integer, String> repeat = (s, n) -> s.repeat(n);
System.out.println(repeat.apply("Ha", 3));  // HaHaHa

BiFunction<Integer, Integer, Integer> power = (base, exp) -> (int) Math.pow(base, exp);
System.out.println(power.apply(2, 10));     // 1024
```

---

## 4. UnaryOperator & BinaryOperator

Specializations for when input and output are the same type:

```java
import java.util.function.UnaryOperator;
import java.util.function.BinaryOperator;

// UnaryOperator<T> = Function<T, T>
UnaryOperator<String> shout   = s -> s.toUpperCase() + "!";
UnaryOperator<Integer> double_ = n -> n * 2;

System.out.println(shout.apply("hello"));   // HELLO!
System.out.println(double_.apply(5));       // 10

// BinaryOperator<T> = BiFunction<T, T, T>
BinaryOperator<Integer> add = (a, b) -> a + b;
BinaryOperator<String> concat = (a, b) -> a + " " + b;

System.out.println(add.apply(3, 4));           // 7
System.out.println(concat.apply("Hello", "World")); // Hello World
```

---

## 5. All Four Together

```java
import java.util.function.*;
import java.util.*;
import java.util.stream.*;

public class FunctionalPipeline {
    public static void main(String[] args) {
        List<String> rawData = Arrays.asList("  alice  ", "BOB", "  charlie ", "DIANA");

        // Supplier: provides the initial processing marker
        Supplier<String> separator = () -> "-".repeat(20);

        // Function: normalize each name
        Function<String, String> normalize = s -> s.trim().toLowerCase();

        // Predicate: filter short names
        Predicate<String> isLongEnough = s -> s.length() > 3;

        // Consumer: print result
        Consumer<String> printResult = s -> System.out.println("Processed: " + s);

        System.out.println(separator.get());

        rawData.stream()
               .map(normalize)
               .filter(isLongEnough)
               .forEach(printResult);

        System.out.println(separator.get());
    }
}
// --------------------
// Processed: alice
// Processed: charlie
// Processed: diana
// --------------------
```

---

## Quick Reference Card

| Interface | Signature | Method | Use |
|-----------|-----------|--------|-----|
| `Predicate<T>` | `T → boolean` | `test(T t)` | Test/filter |
| `Consumer<T>` | `T → void` | `accept(T t)` | Side effects |
| `Supplier<T>` | `() → T` | `get()` | Provide values |
| `Function<T,R>` | `T → R` | `apply(T t)` | Transform |
| `BiConsumer<T,U>` | `T,U → void` | `accept(T,U)` | Two inputs, action |
| `BiFunction<T,U,R>` | `T,U → R` | `apply(T,U)` | Two inputs, transform |
| `UnaryOperator<T>` | `T → T` | `apply(T t)` | Transform same type |
| `BinaryOperator<T>` | `T,T → T` | `apply(T,T)` | Combine same type |

---

## Today's Practice (10 mins)

```java
public class Practice {
    // Generic method using all four interfaces
    public static <T, R> List<R> transform(
            List<T> items,
            Predicate<T> filter,
            Function<T, R> mapper,
            Consumer<R> logger) {

        List<R> result = items.stream()
            .filter(filter)
            .map(mapper)
            .collect(Collectors.toList());

        result.forEach(logger);
        return result;
    }

    public static void main(String[] args) {
        List<String> words = Arrays.asList("apple", "hi", "banana", "ok", "cherry");

        List<String> result = transform(
            words,
            w -> w.length() > 3,          // Predicate
            String::toUpperCase,           // Function
            w -> System.out.println("✓ " + w)  // Consumer
        );
    }
}
```

---

## Spring Boot Connection
- `Function<T,R>` used in `map()` on Streams when transforming entities to DTOs
- `Supplier<T>` used in `orElseGet()` for lazy DB lookups
- Spring Security's `UserDetailsService` is essentially a `Function<String, UserDetails>`
- `BinaryOperator` used in `reduce()` for aggregations

---

## Key Takeaways
- `Supplier<T>` — no input, produces a value, use for lazy evaluation
- `Function<T,R>` — transforms T to R, compose with `andThen()` or `compose()`
- `UnaryOperator<T>` — Function when input/output same type
- `BinaryOperator<T>` — combine two same-type values
- All can be assigned lambdas and combined fluently
