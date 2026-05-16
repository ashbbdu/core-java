# Day 42 — Interview Prep: Advanced Questions + Design
**Interview Prep Day | Time: 30–45 mins**

---

## 1. Design Pattern Questions

### Q: When would you use Singleton vs Prototype scope in Spring?

```java
// Singleton (default) — one instance shared across all requests
// Use for: stateless services, repositories, caches
@Service
public class UserService { }  // one instance, thread-safe

// Prototype — new instance per injection
// Use for: stateful objects, non-thread-safe classes
@Component
@Scope("prototype")
public class ReportGenerator {
    private List<String> data = new ArrayList<>();  // stateful — each call gets fresh list
}
```

### Q: Explain the Builder pattern and when to use it.

```java
// Use when: too many constructor params, many optional fields, immutability needed
User user = User.builder()
    .name("Alice")
    .email("alice@test.com")
    .age(30)
    .build();

// Without builder: confusing, error-prone
User user = new User("Alice", "alice@test.com", 30, null, null, null, true, false, null);
// What is the 7th parameter? 8th?
```

### Q: How does Strategy differ from Factory?

```java
// Factory — CREATES different objects
Shape shape = ShapeFactory.create("CIRCLE");  // decides which class to instantiate

// Strategy — SWAPS algorithms at runtime
calculator.setOperation(new AddOperation());   // decides how to behave
calculator.setOperation(new MultiplyOperation());
// Same object, different behavior
```

---

## 2. Multithreading Questions

### Q: What is a race condition? How do you fix it?

```java
// Race condition: two threads read-modify-write same variable without synchronization
class Counter {
    int count = 0;
    void increment() { count++; }  // read, add, write — 3 operations, not atomic
}

// Thread A reads 5, Thread B reads 5, both write 6 — should be 7!

// Fix 1: synchronized
synchronized void increment() { count++; }

// Fix 2: AtomicInteger (preferred for simple counters)
AtomicInteger count = new AtomicInteger(0);
count.incrementAndGet();
```

### Q: What is deadlock and how to prevent it?

```java
// Deadlock: Thread A holds Lock1, needs Lock2.
//           Thread B holds Lock2, needs Lock1. Both wait forever.

// Prevention: always acquire locks in the same order
// Thread A: always lock A then B
// Thread B: always lock A then B  ← same order!

// Or: use tryLock with timeout
if (lock1.tryLock(1, TimeUnit.SECONDS)) {
    try {
        if (lock2.tryLock(1, TimeUnit.SECONDS)) {
            try { doWork(); }
            finally { lock2.unlock(); }
        }
    } finally { lock1.unlock(); }
}
```

### Q: What is the difference between Future and CompletableFuture?

```java
// Future — basic async, can only get() (blocks) or cancel()
Future<String> f = executor.submit(() -> fetchData());
String result = f.get();  // blocks

// CompletableFuture — full pipeline, non-blocking
CompletableFuture.supplyAsync(() -> fetchData())
    .thenApply(data -> process(data))
    .thenAccept(System.out::println)
    .exceptionally(ex -> { log(ex); return null; });
// Non-blocking, chainable, composable
```

---

## 3. JVM Questions

### Q: What is garbage collection?

```java
// GC automatically reclaims memory of unreachable objects
User user = new User("Alice");  // user object on heap
user = null;                    // object now unreachable — eligible for GC

// Cannot force GC (System.gc() is just a hint)
// Three generations: Young → Old → Metaspace
// Full GC = stop-the-world pause → tune to minimize this
```

### Q: What causes OutOfMemoryError?

```java
// 1. Memory leak — objects stay reachable but unused
static List<byte[]> leak = new ArrayList<>();
while (true) leak.add(new byte[1024 * 1024]);  // never cleaned

// 2. Loading too much data
List<Record> all = db.findAll();  // 10M records → OOM

// 3. Too many threads (each has its own stack)
// Fix: paginate, use lazy loading, fix leaks, increase -Xmx
```

---

## 4. SOLID Application Question

### Q: Show how you'd refactor this class to follow SOLID.

```java
// Violation
class OrderProcessor {
    void process(Order order) {
        // validate
        if (order.getTotal() <= 0) throw new RuntimeException("Invalid total");
        // save to DB
        DatabaseHelper.save(order);
        // send email
        EmailClient.send(order.getEmail(), "Order confirmed");
        // log
        System.out.println("Processed: " + order.getId());
    }
}
```

**Refactored:**

```java
// S: separate responsibilities
class OrderValidator { boolean validate(Order o) { return o.getTotal() > 0; } }
class OrderRepository { void save(Order o) { /* DB */ } }
class OrderNotifier   { void notify(Order o) { /* email */ } }
class OrderLogger     { void log(Order o) { /* log */ } }

// O: OrderService closed to modification
// D: depends on abstractions
class OrderService {
    private final OrderRepository repo;
    private final OrderNotifier notifier;
    private final OrderLogger logger;

    OrderService(OrderRepository repo, OrderNotifier notifier, OrderLogger logger) {
        this.repo = repo; this.notifier = notifier; this.logger = logger;
    }

    void process(Order order) {
        if (order.getTotal() <= 0) throw new InvalidOrderException("Invalid total");
        repo.save(order);
        notifier.notify(order);
        logger.log(order);
    }
}
```

---

## 5. Stream Coding Challenges

### Find the second highest salary

```java
Optional<Double> secondHighest = employees.stream()
    .mapToDouble(Employee::getSalary)
    .boxed()
    .distinct()
    .sorted(Comparator.reverseOrder())
    .skip(1)
    .findFirst();
```

### Flatten and count word frequency

```java
Map<String, Long> wordFreq = sentences.stream()
    .flatMap(s -> Arrays.stream(s.toLowerCase().split("\\W+")))
    .filter(w -> !w.isBlank())
    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
```

### Partition employees by salary

```java
Map<Boolean, List<String>> partitioned = employees.stream()
    .collect(Collectors.partitioningBy(
        e -> e.getSalary() > 70000,
        Collectors.mapping(Employee::getName, Collectors.toList())));

List<String> highEarners = partitioned.get(true);
List<String> lowEarners  = partitioned.get(false);
```

### Longest increasing subsequence count

```java
int maxConsecutive(List<Integer> nums) {
    return IntStream.range(0, nums.size() - 1)
        .filter(i -> nums.get(i+1) > nums.get(i))
        .boxed()
        .collect(Collectors.groupingBy(
            i -> i - nums.stream().limit(i+1).mapToInt(Integer::intValue)
                   .asLongStream().filter(n -> n > 0).count(),
            Collectors.counting()))
        .values().stream()
        .mapToLong(Long::longValue)
        .max()
        .orElse(0L)
        + 1;
}
// Actually just use a loop for this — streams make it harder here
```

---

## 6. System Design Basics

### Q: How would you design a rate limiter?

```java
class TokenBucketRateLimiter {
    private final int maxTokens;
    private final int refillRate;  // tokens per second
    private int tokens;
    private long lastRefillTime;

    TokenBucketRateLimiter(int maxTokens, int refillRate) {
        this.maxTokens = maxTokens;
        this.refillRate = refillRate;
        this.tokens = maxTokens;
        this.lastRefillTime = System.currentTimeMillis();
    }

    synchronized boolean allowRequest() {
        refill();
        if (tokens > 0) {
            tokens--;
            return true;
        }
        return false;
    }

    private void refill() {
        long now = System.currentTimeMillis();
        long elapsed = (now - lastRefillTime) / 1000;
        tokens = Math.min(maxTokens, tokens + (int)(elapsed * refillRate));
        lastRefillTime = now;
    }
}
```

---

## 7. Annotated Learning Summary

### What you now know that Spring Boot uses daily:

```
Exception Handling    → @ControllerAdvice, @ExceptionHandler, custom exceptions
Day7               → Service methods, DTO transformation, filtering
Optional              → Repository return values, null-safe access
Generics              → JpaRepository<T, ID>, ResponseEntity<T>
Functional Interfaces → Lambda in config, callbacks
CompletableFuture      → @Async methods, parallel service calls
Annotations+Reflection → How @Autowired, @GetMapping, @Transactional work
Design Patterns       → @Bean (Factory), Singleton beans, Strategy, Observer
SOLID                 → Spring's architecture embodies all 5 principles
Collections           → List, Map, Set for request/response data
Date/Time API         → @CreatedDate, @JsonFormat
Serialization         → Jackson JSON, Redis cache
File I/O              → MultipartFile, CSV processing
```

---

## Today's Final Practice (15 mins)

Design a thread-safe in-memory cache with expiry:

```java
class ExpiringCache<K, V> {
    private final Map<K, CacheEntry<V>> store = new ConcurrentHashMap<>();
    private final long ttlMillis;

    ExpiringCache(long ttlMillis) { this.ttlMillis = ttlMillis; }

    public void put(K key, V value) {
        store.put(key, new CacheEntry<>(value, System.currentTimeMillis() + ttlMillis));
    }

    public Optional<V> get(K key) {
        CacheEntry<V> entry = store.get(key);
        if (entry == null || System.currentTimeMillis() > entry.expiresAt()) {
            store.remove(key);
            return Optional.empty();
        }
        return Optional.of(entry.value());
    }

    record CacheEntry<V>(V value, long expiresAt) {}
}

// Test
ExpiringCache<String, String> cache = new ExpiringCache<>(1000);  // 1 second TTL
cache.put("key", "value");
System.out.println(cache.get("key"));   // Optional[value]
Thread.sleep(1500);
System.out.println(cache.get("key"));   // Optional.empty
```

---

## Key Takeaways
- Race conditions → synchronized or AtomicInteger
- Deadlock → consistent lock ordering + tryLock with timeout
- CompletableFuture > Future for async pipelines
- SOLID refactoring: split classes by responsibility, inject via interfaces
- Day7 solve most collection processing elegantly
- You're now ready to start Spring Boot!
