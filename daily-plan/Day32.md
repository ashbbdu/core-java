# Day 32 — Multithreading Deep Dive + CompletableFuture Review
**Consolidation Day | Time: 30–45 mins**

---

## Today's Goal

Review and deepen multithreading concepts with practical patterns used in Spring Boot backends.

---

## 1. Thread-Safe Data Structures

Instead of `synchronized` blocks, use concurrent collections from `java.util.concurrent`:

```java
import java.util.concurrent.*;

// ConcurrentHashMap — thread-safe HashMap, no need to synchronize
ConcurrentHashMap<String, Integer> concurrentMap = new ConcurrentHashMap<>();
concurrentMap.put("key", 1);
concurrentMap.computeIfAbsent("key2", k -> 42);  // atomic check-then-put

// CopyOnWriteArrayList — reads are fast (no lock), writes copy the list
// Use when reads >> writes (listeners, config)
CopyOnWriteArrayList<String> cowList = new CopyOnWriteArrayList<>();
cowList.add("item");

// BlockingQueue — producer-consumer pattern
BlockingQueue<String> queue = new LinkedBlockingQueue<>(100);  // capacity 100
queue.put("task");          // blocks if full
String task = queue.take(); // blocks if empty
queue.offer("task", 1, TimeUnit.SECONDS);  // timeout version
```

---

## 2. CountDownLatch — Wait for Multiple Threads

```java
import java.util.concurrent.CountDownLatch;

// Scenario: wait for 3 services to initialize before starting
CountDownLatch latch = new CountDownLatch(3);  // count = 3

// Each service thread calls countDown() when ready
Runnable serviceInit = () -> {
    try {
        Thread.sleep(1000);  // simulate initialization
        System.out.println(Thread.currentThread().getName() + " ready");
        latch.countDown();   // decrement count
    } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
};

ExecutorService executor = Executors.newFixedThreadPool(3);
executor.submit(serviceInit);
executor.submit(serviceInit);
executor.submit(serviceInit);

latch.await();  // blocks until count reaches 0
System.out.println("All services ready — starting application");
executor.shutdown();
```

---

## 3. Semaphore — Limit Concurrent Access

```java
import java.util.concurrent.Semaphore;

// Allow max 3 threads to access a resource simultaneously
Semaphore semaphore = new Semaphore(3);

// Rate limiting example
class ApiClient {
    private final Semaphore semaphore = new Semaphore(5);  // max 5 concurrent calls

    public String callApi(String endpoint) throws InterruptedException {
        semaphore.acquire();  // blocks if 5 threads already inside
        try {
            // make API call
            return httpClient.get(endpoint);
        } finally {
            semaphore.release();  // always release
        }
    }
}
```

---

## 4. CompletableFuture Patterns Review

### Parallel Service Calls Pattern

```java
@Service
public class ProductDetailService {

    public ProductDetail getFullDetail(String productId) throws Exception {
        // Three independent service calls — run in parallel
        CompletableFuture<Product>      productFuture   = CompletableFuture.supplyAsync(() -> productService.get(productId));
        CompletableFuture<List<Review>> reviewsFuture   = CompletableFuture.supplyAsync(() -> reviewService.getReviews(productId));
        CompletableFuture<Integer>      inventoryFuture = CompletableFuture.supplyAsync(() -> inventoryService.getStock(productId));

        // Wait for all three — total time = max(individual times), not sum
        CompletableFuture.allOf(productFuture, reviewsFuture, inventoryFuture).get();

        return ProductDetail.builder()
            .product(productFuture.get())
            .reviews(reviewsFuture.get())
            .inStock(inventoryFuture.get() > 0)
            .build();
    }
}
```

### Timeout with CompletableFuture (Java 9+)

```java
CompletableFuture<String> result = CompletableFuture.supplyAsync(() -> {
    // slow operation...
    return fetchData();
}).completeOnTimeout("default-value", 2, TimeUnit.SECONDS);  // fallback after 2s

String value = result.get();
```

### Chaining with Error Recovery

```java
CompletableFuture<UserProfile> profile = CompletableFuture
    .supplyAsync(() -> primaryService.getProfile(userId))
    .exceptionally(ex -> {
        log.warn("Primary service failed, trying fallback", ex);
        return fallbackService.getProfile(userId);  // try fallback
    })
    .thenApply(p -> enrichProfile(p));
```

---

## 5. ThreadLocal — Per-Thread Context

```java
// Store data per-thread — useful for request context in Spring
class RequestContext {
    private static final ThreadLocal<String> currentUser = new ThreadLocal<>();

    public static void setUser(String user) { currentUser.set(user); }
    public static String getUser() { return currentUser.get(); }
    public static void clear() { currentUser.remove(); }  // IMPORTANT in thread pools!
}

// In a Spring filter:
// 1. Set at request start
RequestContext.setUser(extractUserFromToken(request));

// 2. Any service in the same thread can access it
String user = RequestContext.getUser();

// 3. Clear at end of request
RequestContext.clear();
```

Spring's `SecurityContextHolder` uses ThreadLocal internally to store the authenticated user per request.

---

## 6. Producer-Consumer Pattern

```java
class ProducerConsumerDemo {
    static BlockingQueue<String> queue = new LinkedBlockingQueue<>(10);
    static volatile boolean producing = true;

    static void produce() throws InterruptedException {
        for (int i = 1; i <= 20; i++) {
            queue.put("Task-" + i);
            System.out.println("Produced: Task-" + i);
            Thread.sleep(50);
        }
        producing = false;
    }

    static void consume() throws InterruptedException {
        while (producing || !queue.isEmpty()) {
            String task = queue.poll(100, TimeUnit.MILLISECONDS);
            if (task != null) {
                System.out.println("Consumed: " + task);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Thread producer = new Thread(() -> { try { produce(); } catch (Exception e) {} });
        Thread consumer1 = new Thread(() -> { try { consume(); } catch (Exception e) {} });
        Thread consumer2 = new Thread(() -> { try { consume(); } catch (Exception e) {} });

        producer.start();
        consumer1.start();
        consumer2.start();

        producer.join(); consumer1.join(); consumer2.join();
    }
}
```

---

## 7. Virtual Threads (Java 21+) — Future Knowledge

```java
// Java 21+ — lightweight threads, one per task is now fine
try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (int i = 0; i < 100_000; i++) {
        executor.submit(() -> {
            Thread.sleep(1000);  // blocking is now cheap
            return "done";
        });
    }
}
// Can create millions of virtual threads — OS threads no longer the bottleneck
```

Spring Boot 3.2+ supports virtual threads via `spring.threads.virtual.enabled=true`.

---

## Concurrency Quick Reference

| Need | Tool |
|------|------|
| Run task, get result | `ExecutorService` + `Future` |
| Async pipeline | `CompletableFuture` |
| Count down to zero | `CountDownLatch` |
| Limit concurrent access | `Semaphore` |
| Thread-safe HashMap | `ConcurrentHashMap` |
| Producer-Consumer queue | `BlockingQueue` |
| Per-thread data | `ThreadLocal` |
| Simple counter | `AtomicInteger` |
| Mutable shared state | `synchronized` / `Lock` |

---

## Today's Practice (10 mins)

```java
// Simulate fetching dashboard data for 3 users in parallel
public class DashboardService {
    public static Map<String, String> fetchDashboard(String userId) throws Exception {
        CompletableFuture<String> profileFuture = CompletableFuture.supplyAsync(() -> {
            sleep(300); return "Profile:" + userId;
        });
        CompletableFuture<String> statsFuture = CompletableFuture.supplyAsync(() -> {
            sleep(200); return "Stats:" + userId;
        });
        CompletableFuture<String> alertsFuture = CompletableFuture.supplyAsync(() -> {
            sleep(400); return "Alerts:" + userId;
        });

        CompletableFuture.allOf(profileFuture, statsFuture, alertsFuture).get();

        Map<String, String> result = new HashMap<>();
        result.put("profile", profileFuture.get());
        result.put("stats",   statsFuture.get());
        result.put("alerts",  alertsFuture.get());
        return result;
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public static void main(String[] args) throws Exception {
        long start = System.currentTimeMillis();
        Map<String, String> dashboard = fetchDashboard("user123");
        dashboard.forEach((k, v) -> System.out.println(k + ": " + v));
        System.out.println("Time: " + (System.currentTimeMillis() - start) + "ms");
        // Time: ~400ms (max), not 900ms (sum)
    }
}
```

---

## Key Takeaways
- `ConcurrentHashMap`, `CopyOnWriteArrayList`, `BlockingQueue` = thread-safe collections
- `CountDownLatch` = wait for N threads to finish before proceeding
- `Semaphore` = limit concurrent access to a resource (rate limiting)
- `ThreadLocal` = per-thread data — always clean up in thread pools
- `CompletableFuture.allOf()` = parallel calls, total time = max not sum
- Virtual threads (Java 21) = millions of cheap threads, great for I/O-bound work
