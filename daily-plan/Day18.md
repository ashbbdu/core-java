# Day 18 — Garbage Collection, Memory Leaks & OOM Errors
**Phase 7 | Time: 30–45 mins**

---

## 1. Garbage Collection (GC)

Java automatically reclaims heap memory occupied by objects that are no longer reachable. You don't call `free()` like in C — the GC does it.

### How GC Decides What to Collect

**Reachable object** = an object that can be reached starting from a GC root.

GC roots include:
- Local variables in active threads
- Static variables
- Active thread references

```java
User u = new User("Alice");  // User object is reachable via 'u'
u = null;                     // now unreachable — eligible for GC
// GC may collect the User object at any time after this
```

```java
List<String> list = new ArrayList<>();
list.add("hello");
list = null;  // ArrayList and all its strings become unreachable → GC eligible
```

---

## 2. GC Generations

```
Heap
├── Young Generation (small, collected frequently — Minor GC)
│   ├── Eden     ← new objects born here
│   ├── Survivor 0
│   └── Survivor 1
└── Old Generation (large, collected rarely — Major/Full GC)
```

**GC flow:**
1. New object created in **Eden**
2. Eden fills → **Minor GC** runs; surviving objects move to Survivor space
3. Object survives several GCs → **promoted to Old Generation**
4. Old Generation fills → **Full GC** (Stop-The-World — everything pauses)

---

## 3. GC Algorithms (just know these exist)

| Algorithm | Use case |
|-----------|----------|
| Serial GC | Single-threaded, small apps |
| Parallel GC | Multi-threaded, throughput focus (default in Java 8) |
| G1 GC | Balanced throughput + latency (default Java 9+) |
| ZGC | Very low pause times (Java 15+) |

Set via: `java -XX:+UseG1GC MyApp`

---

## 4. OutOfMemoryError

Occurs when JVM cannot allocate more heap space.

```
java.lang.OutOfMemoryError: Java heap space
java.lang.OutOfMemoryError: GC overhead limit exceeded
java.lang.OutOfMemoryError: Metaspace
```

### Causes:
```java
// Cause 1: Infinite accumulation (leak)
static List<byte[]> data = new ArrayList<>();
while (true) {
    data.add(new byte[1024 * 1024]);  // adds 1MB forever → OOM
}

// Cause 2: Too-large single allocation
byte[] huge = new byte[Integer.MAX_VALUE];  // 2GB allocation → OOM

// Cause 3: Too many objects (realistic bug)
// Loading entire DB table into memory instead of paginating
List<Record> all = database.findAll();  // 10 million records → OOM
```

### How to Fix:
- Paginate results instead of loading all
- Increase heap: `java -Xmx2g`
- Find and fix memory leaks (see below)

---

## 5. Memory Leaks in Java

A memory leak = objects are no longer used but still reachable → GC cannot collect them.

### Leak 1: Static Collections

```java
class LeakyCache {
    // static field keeps reference forever
    static List<byte[]> cache = new ArrayList<>();

    static void cacheData(byte[] data) {
        cache.add(data);  // grows forever, never cleaned
    }
}
```

**Fix:** Use `WeakHashMap` or implement eviction.

### Leak 2: Unclosed Resources

```java
// LEAK — connection never closed
Connection conn = dataSource.getConnection();
// if exception occurs before close()... connection leaks
Statement stmt = conn.createStatement();

// FIX — try-with-resources
try (Connection conn = dataSource.getConnection();
     Statement stmt = conn.createStatement()) {
    // auto-closed on exit
}
```

### Leak 3: Listeners/Observers Never Removed

```java
class EventManager {
    List<EventListener> listeners = new ArrayList<>();

    void addListener(EventListener l) {
        listeners.add(l);  // if nobody removes, listener object stays alive
    }

    void removeListener(EventListener l) {
        listeners.remove(l);  // must call this when done
    }
}
```

### Leak 4: ThreadLocal Not Cleaned Up

```java
ThreadLocal<UserContext> userContext = new ThreadLocal<>();

// In thread pool — thread is reused after request, old context stays!
userContext.set(new UserContext());
// ... process request...
userContext.remove();  // MUST call this in thread pool environments!
```

---

## 6. System.gc() — Don't Use It

```java
System.gc();  // suggests GC to run, but doesn't guarantee it — useless
```

Let the JVM manage GC. Calling `System.gc()` in production is an anti-pattern.

---

## 7. finalize() — Deprecated, Avoid

`finalize()` was a method called before GC. It's deprecated and removed in Java 18+. Use `try-with-resources` instead.

---

## 8. Diagnosing Memory Issues

### JVM Flags for GC Logging
```bash
java -verbose:gc -Xlog:gc* MyApp
```

### Heap Dump
```bash
# On OOM, automatically dump heap
java -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heap.hprof MyApp
```

Analyze heap dump with: **VisualVM**, **Eclipse MAT**, or **JProfiler**.

### Quick Check — Memory Stats in Code
```java
Runtime rt = Runtime.getRuntime();
long usedMB = (rt.totalMemory() - rt.freeMemory()) / 1024 / 1024;
System.out.println("Used heap: " + usedMB + " MB");
```

---

## Today's Summary — Errors Compared

| Error | Cause | Memory |
|-------|-------|--------|
| `StackOverflowError` | Infinite recursion | Stack full |
| `OutOfMemoryError: Java heap space` | Too many/large objects | Heap full |
| `OutOfMemoryError: Metaspace` | Too many loaded classes | Method Area full |

---

## Common Interview Questions on This Topic

1. **What is the difference between Stack and Heap?** → Stack per-thread for frames; Heap shared for objects.
2. **Can you cause StackOverflowError without recursion?** → Yes, very deep call chains.
3. **What causes OutOfMemoryError?** → Memory leaks, loading too much data, insufficient heap.
4. **Is Java memory-leak-free?** → No, logical leaks (reachable but unused objects) can occur.
5. **What is a GC root?** → Entry point from which objects are considered reachable.

---

## Spring Boot Connection
- Spring singleton beans never get GC'd (live for app lifetime) — make sure they don't grow unboundedly
- `@RequestScope` beans are eligible for GC after request completes
- Always close `EntityManager`, `Connection`, streams — Spring handles most via `@Transactional`
- `ThreadLocal` in filters must be cleaned — Spring's `RequestContextHolder` does this
- Spring Boot Actuator: `/actuator/metrics/jvm.memory.used` to monitor heap in production

---

## Key Takeaways
- GC automatically reclaims unreachable objects — you don't manage memory manually
- Young Gen → Old Gen → Full GC (stop-the-world pause)
- `OutOfMemoryError` = heap exhausted; `StackOverflowError` = stack exhausted
- Memory leaks = still reachable but logically unused (static lists, unclosed resources, ThreadLocal)
- Use try-with-resources to prevent resource leaks
- Diagnose with heap dumps + VisualVM
