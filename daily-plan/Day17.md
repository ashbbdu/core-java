# Day 17 — JVM Internals: Heap vs Stack
**Phase 7 | Time: 30–45 mins**

---

## Why JVM Internals?

Understanding how the JVM stores data helps you:
- Debug `OutOfMemoryError` and `StackOverflowError`
- Write memory-efficient code
- Understand how Spring beans are stored
- Answer senior-level interview questions

---

## 1. JVM Memory Areas

```
JVM Memory
├── Heap              ← Objects, class instances, arrays
├── Stack             ← Method call frames, local variables, references
├── Method Area       ← Class metadata, static variables, bytecode
├── PC Register       ← Current instruction pointer per thread
└── Native Method Stack ← For native (non-Java) method calls
```

---

## 2. Stack Memory

Each thread has its **own** stack. When a method is called, a **stack frame** is pushed. When it returns, the frame is popped.

```
main() calls methodA() which calls methodB()

Stack (Thread-1):
┌─────────────┐  ← TOP (most recent call)
│  methodB()  │  local vars: x=5
├─────────────┤
│  methodA()  │  local vars: name="Alice"
├─────────────┤
│   main()    │  local vars: args=[]
└─────────────┘
```

**Stack stores:**
- Method parameters
- Local variables (primitives are stored directly; references to objects on heap)
- Return address (where to go after method returns)

**Stack characteristics:**
- Fast access (LIFO — last in, first out)
- Small size (typically 256KB–1MB per thread)
- Automatically managed — frame pushed on call, popped on return
- Thread-local — no sharing between threads

```java
public static void greet(String name) {  // 'name' reference is on stack
    int length = name.length();           // 'length' int is on stack
    System.out.println("Hello " + name);
}   // frame popped, 'name' and 'length' gone
```

---

## 3. Heap Memory

Shared across all threads. Objects created with `new` live here.

```
Heap
├── Young Generation (new objects)
│   ├── Eden Space    ← new objects first created here
│   ├── Survivor S0   ← objects that survived one GC cycle
│   └── Survivor S1
└── Old Generation    ← long-lived objects
    └── Tenured Space
```

**Heap stores:**
- All objects (`new User()`, `new ArrayList<>()`, etc.)
- Arrays
- Instance variables of objects

```java
String name = "Alice";         // "Alice" object is on Heap
                               // 'name' reference (address) is on Stack
User user = new User("Bob");   // User object on Heap
                               // 'user' reference on Stack
```

---

## 4. Stack vs Heap — Side by Side

```java
public class Demo {
    static String appName = "MyApp";  // in Method Area (static)

    String instanceName = "instance"; // in Heap (part of object)

    public void show(int count) {     // 'count' on Stack
        String msg = "Hi";            // 'msg' reference on Stack, "Hi" String on Heap
        List<String> list = new ArrayList<>();  // reference on Stack, ArrayList on Heap
    }
}
```

| | Stack | Heap |
|-|-------|------|
| Scope | Method-level | Application-level |
| Size | Small (per thread) | Large (shared) |
| Lifetime | Until method returns | Until GC collects |
| Access | Fast | Slower |
| Thread safety | Thread-local (safe) | Shared (needs synchronization) |
| Error | StackOverflowError | OutOfMemoryError |

---

## 5. StackOverflowError

Occurs when the stack runs out of space — usually from **infinite recursion**.

```java
public static int factorial(int n) {
    return n * factorial(n - 1);  // forgot base case!
    // Each call adds a frame → stack fills up → StackOverflowError
}

// Correct:
public static int factorial(int n) {
    if (n <= 1) return 1;        // base case stops recursion
    return n * factorial(n - 1);
}
```

The stack trace for StackOverflowError shows the same method repeated hundreds of times.

---

## 6. String Pool (special area in Heap)

Java maintains a pool of String literals to save memory:

```java
String a = "hello";           // stored in String pool
String b = "hello";           // reuses same pool entry

String c = new String("hello"); // new object on Heap (NOT in pool)

System.out.println(a == b);    // true  (same reference from pool)
System.out.println(a == c);    // false (different objects)
System.out.println(a.equals(c)); // true (same content)
```

**Rule:** Always use `.equals()` for String comparison, never `==`.

---

## 7. Method Area (Metaspace in Java 8+)

Stores:
- Class definitions (bytecode)
- Static variables
- Constant pool

```java
class Counter {
    static int total = 0;          // in Method Area/Metaspace — shared across all instances
    int count = 0;                  // in Heap — per object

    void increment() {
        total++;   // modifying shared static — needs synchronization in multithreaded code
        count++;
    }
}
```

---

## 8. Memory in Practice

```java
public class MemoryExample {
    public static void main(String[] args) {
        // JVM heap info
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();   // total heap JVM has
        long freeMemory  = runtime.freeMemory();    // unused heap
        long usedMemory  = totalMemory - freeMemory;
        long maxMemory   = runtime.maxMemory();     // max heap JVM can use (-Xmx)

        System.out.println("Used:  " + usedMemory / 1024 / 1024 + " MB");
        System.out.println("Total: " + totalMemory / 1024 / 1024 + " MB");
        System.out.println("Max:   " + maxMemory / 1024 / 1024 + " MB");
    }
}
```

**JVM startup flags:**
```bash
java -Xms256m -Xmx1g -Xss512k MyApp
#    min heap  max heap  stack size per thread
```

---

## Today's Practice (10 mins)

Trace what goes where for this code:

```java
public class Tracer {
    static int instanceCount = 0;  // Q: Where is this?

    String id;                      // Q: Where is this?

    public Tracer(String id) {
        this.id = id;               // Q: Where is 'id' reference?
        instanceCount++;
    }

    public String describe() {
        int len = id.length();      // Q: Where is 'len'?
        return "Tracer[" + id + "]"; // Q: Where is the returned String object?
    }

    public static void main(String[] args) {
        Tracer t1 = new Tracer("A");  // Q: Where is t1? Where is the Tracer object?
        Tracer t2 = new Tracer("B");
        System.out.println(t1.describe());
    }
}
```

**Answers:**
- `instanceCount` → Method Area (static)
- `id` field → Heap (part of Tracer object)
- `id` reference in constructor → Stack
- `len` in `describe()` → Stack
- Returned String → Heap
- `t1` reference → Stack; Tracer object `new Tracer("A")` → Heap

---

## Spring Boot Connection
- Spring beans live on the **Heap** — singleton beans exist for the entire app lifetime
- Request-scoped beans are created per HTTP request thread
- Large response objects processed in service layer → memory impact on Heap
- JVM tuning for Spring Boot: `-Xmx512m` for typical app, higher for big data processing
- Memory leaks in Spring = holding references to beans longer than needed

---

## Key Takeaways
- Stack: per-thread, fast, small, method frames + local vars + references
- Heap: shared, large, all objects and arrays
- Method Area: class metadata, static variables
- `StackOverflowError` = stack full (infinite recursion)
- `OutOfMemoryError` = heap full (Day 18)
- String pool saves memory — use `.equals()` not `==` for Strings
