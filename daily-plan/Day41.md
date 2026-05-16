# Day 41 — Interview Prep: Common Java Questions & Code Patterns
**Interview Prep Day | Time: 30–45 mins**

---

## Today's Goal

Review the most common Java interview questions asked at beginner-to-mid level Spring Boot roles. Answer each with code.

---

## 1. Core Java Questions

### Q: What is the difference between == and equals()?

```java
String a = "hello";
String b = "hello";
String c = new String("hello");

a == b        // true  — same reference (String pool)
a == c        // false — different objects
a.equals(c)   // true  — same content

// Rule: always use equals() for object comparison
// == only for primitives and null checks
```

### Q: What is the difference between String, StringBuilder, and StringBuffer?

```java
// String — immutable, thread-safe, slow for concatenation
String s = "Hello";
s += " World";  // creates new object

// StringBuilder — mutable, NOT thread-safe, fast
StringBuilder sb = new StringBuilder("Hello");
sb.append(" World");  // modifies in place

// StringBuffer — mutable, thread-safe (synchronized), slower than StringBuilder
StringBuffer sbuf = new StringBuffer("Hello");
sbuf.append(" World");  // thread-safe
```

Use `StringBuilder` in single-threaded code (service methods). `StringBuffer` almost never.

### Q: What is autoboxing/unboxing?

```java
// Autoboxing: primitive → wrapper (automatic)
int i = 5;
Integer obj = i;  // autoboxed

// Unboxing: wrapper → primitive (automatic)
Integer obj2 = 10;
int j = obj2;     // unboxed

// Pitfall: NullPointerException on unboxing
Integer nullInt = null;
int x = nullInt;  // NullPointerException!
```

---

## 2. OOP Questions

### Q: What is the difference between abstract class and interface?

```java
// Abstract class: partial implementation, has state, one parent only
abstract class Animal {
    String name;  // can have fields
    abstract void speak();
    void breathe() { System.out.println("breathing"); }  // concrete method
}

// Interface: pure contract (Java 8+ allows default), no state
interface Flyable {
    void fly();
    default void land() { System.out.println("landing"); }  // default method
}

// Can implement multiple interfaces, only extend one abstract class
class Bat extends Animal implements Flyable { }
```

### Q: Explain polymorphism with an example.

```java
interface Shape { double area(); }

class Circle implements Shape { double area() { return Math.PI * r * r; } }
class Square implements Shape { double area() { return side * side; } }

// Same method call, different behavior based on runtime type
List<Shape> shapes = List.of(new Circle(5), new Square(4));
double total = shapes.stream().mapToDouble(Shape::area).sum();
// Circle area + Square area — polymorphism handles the dispatch
```

---

## 3. Collections Questions

### Q: What is the difference between ArrayList and LinkedList?

| | ArrayList | LinkedList |
|--|-----------|------------|
| Internal | Dynamic array | Doubly linked nodes |
| `get(i)` | O(1) | O(n) |
| `add/remove` at middle | O(n) | O(1) if you have node |
| Memory | Less | More (stores prev/next pointers) |
| Use | Most cases | Frequent head/tail operations |

### Q: Why does HashMap need hashCode and equals?

```java
class User {
    Long id;
    // If you don't override:
    // hashCode() — uses memory address → two "equal" users hash differently
    // equals() — uses reference → two objects with same data are "not equal"

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public boolean equals(Object o) {
        return o instanceof User && Objects.equals(id, ((User)o).id);
    }
}

// Without override: Map has duplicate keys, Set has duplicate elements
Set<User> users = new HashSet<>();
users.add(new User(1L, "Alice"));
users.add(new User(1L, "Alice"));  // would NOT be treated as duplicate without override
System.out.println(users.size());  // 1 with override, 2 without
```

---

## 4. Exception Handling Questions

### Q: What is the difference between checked and unchecked exceptions?

```java
// Checked: must handle or declare — compiler enforces
void readFile() throws IOException { }  // must declare
// or
void readFile() {
    try { new FileReader("f"); } catch (IOException e) { }
}

// Unchecked: extends RuntimeException — no forced handling
void divide(int a, int b) {
    if (b == 0) throw new ArithmeticException("by zero");  // no throws declaration
}
```

### Q: What happens in try-catch-finally?

```java
// The order:
// 1. try runs
// 2. if exception: catch runs
// 3. finally ALWAYS runs (even if catch or try has return)

static int test() {
    try {
        return 1;
    } finally {
        System.out.println("finally runs!");  // always prints
        // if finally had return 2, it would override the try's return 1
    }
}
```

---

## 5. Java 8+ Questions

### Q: What is a functional interface?

```java
@FunctionalInterface  // optional annotation, but good practice
interface MyFunction<T, R> {
    R apply(T t);  // exactly ONE abstract method
    // can have default and static methods too
}

// Lambda implements it
MyFunction<String, Integer> length = s -> s.length();
System.out.println(length.apply("Hello"));  // 5
```

### Q: What is the difference between map and flatMap in streams?

```java
List<List<Integer>> nested = List.of(List.of(1, 2), List.of(3, 4));

// map: one element → one element
List<List<Integer>> mapped = nested.stream()
    .map(list -> list)
    .collect(Collectors.toList());  // still nested

// flatMap: one element → stream of elements (flattened)
List<Integer> flat = nested.stream()
    .flatMap(Collection::stream)
    .collect(Collectors.toList());  // [1, 2, 3, 4]
```

### Q: What is Optional and why use it?

```java
// Without Optional — possible NPE
User user = findUser(id);
String email = user.getEmail();  // NPE if user is null

// With Optional — forced null handling
Optional<User> user = findUser(id);
String email = user.map(User::getEmail).orElse("N/A");  // safe
```

---

## 6. Common Coding Patterns

### Reverse a string

```java
String reversed = new StringBuilder("Hello").reverse().toString();
```

### Check palindrome

```java
boolean isPalindrome(String s) {
    String clean = s.toLowerCase().replaceAll("[^a-z0-9]", "");
    int l = 0, r = clean.length() - 1;
    while (l < r) {
        if (clean.charAt(l++) != clean.charAt(r--)) return false;
    }
    return true;
}
```

### Find duplicates in array

```java
List<Integer> findDuplicates(int[] arr) {
    Set<Integer> seen = new HashSet<>();
    return Arrays.stream(arr)
        .boxed()
        .filter(n -> !seen.add(n))  // add returns false if already present
        .distinct()
        .collect(Collectors.toList());
}
```

### Group and count

```java
Map<Character, Long> frequency = "hello world".chars()
    .filter(c -> c != ' ')
    .mapToObj(c -> (char) c)
    .collect(Collectors.groupingBy(c -> c, Collectors.counting()));
```

### Two sum

```java
int[] twoSum(int[] nums, int target) {
    Map<Integer, Integer> seen = new HashMap<>();
    for (int i = 0; i < nums.length; i++) {
        int complement = target - nums[i];
        if (seen.containsKey(complement)) {
            return new int[]{seen.get(complement), i};
        }
        seen.put(nums[i], i);
    }
    return new int[]{};
}
```

---

## 7. JVM Questions

### Q: What is the difference between Heap and Stack?

| | Stack | Heap |
|--|-------|------|
| Stores | Method frames, local vars, references | Objects, arrays |
| Thread | Per-thread | Shared |
| Lifetime | Method lifetime | Until GC |
| Error | StackOverflowError | OutOfMemoryError |

### Q: What causes StackOverflowError?

```java
// Infinite recursion — stack fills up
int factorial(int n) {
    return n * factorial(n - 1);  // forgot base case!
}
```

---

## 8. Quick Fire Questions

| Question | Answer |
|----------|--------|
| Can we override `static` method? | No — static methods are hidden, not overridden |
| Can `interface` have constructor? | No |
| Is `null` an object? | No — it's a literal value for reference types |
| Can `finally` override a return value? | Yes — if `finally` has `return`, it overrides |
| What is `transient`? | Skips field during Java serialization |
| What is `volatile`? | Ensures visibility of variable across threads |
| Can we catch `Error`? | Yes, but shouldn't — errors are JVM-level problems |

---

## Today's Practice (10 mins)

Write a complete method that:
1. Takes `List<String>` of names
2. Returns `Map<Integer, List<String>>` grouping names by their length
3. Sorts names within each group alphabetically
4. Ignores blank/null names

```java
public Map<Integer, List<String>> groupByLength(List<String> names) {
    if (names == null || names.isEmpty()) return Collections.emptyMap();

    return names.stream()
        .filter(n -> n != null && !n.isBlank())
        .collect(Collectors.groupingBy(
            String::length,
            Collectors.collectingAndThen(
                Collectors.toList(),
                list -> list.stream().sorted().collect(Collectors.toList())
            )
        ));
}

// Test
Map<Integer, List<String>> result = groupByLength(
    Arrays.asList("Alice", "Bob", "Charlie", "Anna", "Ed", "David"));
// {2=[Ed], 3=[Bob], 4=[Anna], 5=[Alice, David], 7=[Charlie]}
```

---

## Key Takeaways
- `==` for primitives, `equals()` for objects — always
- Abstract class = state + partial impl; Interface = pure contract
- `hashCode` + `equals` must both be overridden for Map/Set with custom objects
- Checked = compiler enforced; Unchecked = optional handling
- `flatMap` = flatten nested collections; `map` = one-to-one transform
- Know two-pointer, HashMap-based, Stream-based solutions for common problems
