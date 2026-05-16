# Day 16 — CompletableFuture
**Phase 6 | Time: 30–45 mins**

---

## Why CompletableFuture?

`Future` has limitations:
- `get()` blocks the calling thread
- Cannot chain multiple async operations
- Cannot combine results of multiple futures
- No way to handle exceptions in the pipeline

`CompletableFuture` solves all of this — it's the modern way to write async code in Java.

---

## 1. Creating CompletableFuture

```java
import java.util.concurrent.CompletableFuture;

// runAsync — runs Runnable async, no return value
CompletableFuture<Void> cf1 = CompletableFuture.runAsync(() -> {
    System.out.println("Running async: " + Thread.currentThread().getName());
});

// supplyAsync — runs Supplier async, returns a value
CompletableFuture<String> cf2 = CompletableFuture.supplyAsync(() -> {
    // simulates a slow computation
    Thread.sleep(500);
    return "Hello from async!";
});

// get result (blocks)
String result = cf2.get();
System.out.println(result);  // Hello from async!
```

By default, uses `ForkJoinPool.commonPool()`. You can provide your own executor:

```java
ExecutorService myPool = Executors.newFixedThreadPool(5);
CompletableFuture.supplyAsync(() -> fetchData(), myPool);
```

---

## 2. thenApply() — Transform the Result

Like `Stream.map()` — transforms the result when it arrives.

```java
CompletableFuture<String> future = CompletableFuture
    .supplyAsync(() -> "hello")          // async: produces "hello"
    .thenApply(s -> s.toUpperCase())     // transforms: "HELLO"
    .thenApply(s -> "Result: " + s);     // transforms: "Result: HELLO"

System.out.println(future.get());  // Result: HELLO
```

---

## 3. thenAccept() — Consume the Result

Like `Stream.forEach()` — uses the result but returns nothing (`CompletableFuture<Void>`).

```java
CompletableFuture.supplyAsync(() -> "Hello World")
    .thenAccept(s -> System.out.println("Received: " + s));  // prints and returns Void
```

---

## 4. thenRun() — Run After Completion

Runs a `Runnable` after completion, doesn't receive the result:

```java
CompletableFuture.supplyAsync(() -> fetchData())
    .thenRun(() -> System.out.println("Fetch complete, continuing..."));
```

---

## 5. thenCompose() — Chain Dependent Futures (flatMap)

When the next operation also returns a `CompletableFuture`, use `thenCompose` to avoid nesting.

```java
CompletableFuture<User> userFuture = CompletableFuture
    .supplyAsync(() -> fetchUser(userId));

// thenCompose — flatMap for CompletableFuture
CompletableFuture<List<Order>> ordersFuture = userFuture
    .thenCompose(user -> fetchOrders(user.getId()));  // fetchOrders returns CompletableFuture

// Without thenCompose you'd get CompletableFuture<CompletableFuture<List<Order>>> — bad!
```

---

## 6. thenCombine() — Combine Two Independent Futures

Run two futures in parallel and combine their results:

```java
CompletableFuture<String> userFuture = CompletableFuture.supplyAsync(() -> {
    Thread.sleep(300);
    return "Alice";
});

CompletableFuture<Integer> ageFuture = CompletableFuture.supplyAsync(() -> {
    Thread.sleep(500);
    return 30;
});

// Both run in parallel, then combine when both done
CompletableFuture<String> combined = userFuture.thenCombine(ageFuture,
    (name, age) -> name + " is " + age + " years old");

System.out.println(combined.get());  // Alice is 30 years old
// Total time: ~500ms (max of 300 and 500), not 800ms
```

---

## 7. allOf() and anyOf()

```java
CompletableFuture<String> f1 = CompletableFuture.supplyAsync(() -> "Result 1");
CompletableFuture<String> f2 = CompletableFuture.supplyAsync(() -> "Result 2");
CompletableFuture<String> f3 = CompletableFuture.supplyAsync(() -> "Result 3");

// Wait for ALL to complete
CompletableFuture<Void> allDone = CompletableFuture.allOf(f1, f2, f3);
allDone.thenRun(() -> {
    try {
        System.out.println(f1.get() + ", " + f2.get() + ", " + f3.get());
    } catch (Exception e) { }
});
allDone.get();  // wait

// Complete when ANY one finishes
CompletableFuture<Object> anyDone = CompletableFuture.anyOf(f1, f2, f3);
System.out.println(anyDone.get());  // whichever finishes first
```

---

## 8. Exception Handling

```java
CompletableFuture<String> future = CompletableFuture
    .supplyAsync(() -> {
        if (Math.random() > 0.5) throw new RuntimeException("Failed!");
        return "Success";
    })
    .exceptionally(ex -> {
        System.out.println("Exception: " + ex.getMessage());
        return "Default Value";  // fallback
    });

System.out.println(future.get());  // "Success" or "Default Value"
```

```java
// handle() — like exceptionally but runs always, receives result or exception
.handle((result, ex) -> {
    if (ex != null) return "Error: " + ex.getMessage();
    return result.toUpperCase();
})
```

---

## 9. Real-World Pattern — Parallel Service Calls

```java
@Service
public class DashboardService {

    public DashboardData getDashboard(Long userId) throws Exception {
        // Three slow service calls — run them in parallel
        CompletableFuture<User>        userFuture   = CompletableFuture.supplyAsync(() -> userService.getUser(userId));
        CompletableFuture<List<Order>> ordersFuture = CompletableFuture.supplyAsync(() -> orderService.getOrders(userId));
        CompletableFuture<Integer>     pointsFuture = CompletableFuture.supplyAsync(() -> loyaltyService.getPoints(userId));

        // Wait for all, then combine
        CompletableFuture.allOf(userFuture, ordersFuture, pointsFuture).get();

        return new DashboardData(
            userFuture.get(),
            ordersFuture.get(),
            pointsFuture.get()
        );
        // Sequential: ~1500ms. Parallel: ~500ms (max of the three)
    }
}
```

---

## Today's Practice (10 mins)

```java
public class AsyncPipeline {
    static String fetchUser(int id) throws InterruptedException {
        Thread.sleep(300);
        return "User" + id;
    }

    static String processUser(String user) throws InterruptedException {
        Thread.sleep(200);
        return user.toUpperCase() + "_PROCESSED";
    }

    public static void main(String[] args) throws Exception {
        long start = System.currentTimeMillis();

        CompletableFuture<String> result = CompletableFuture
            .supplyAsync(() -> { try { return fetchUser(42); } catch (Exception e) { throw new RuntimeException(e); } })
            .thenApply(user -> { try { return processUser(user); } catch (Exception e) { throw new RuntimeException(e); } })
            .thenApply(processed -> "Final: " + processed)
            .exceptionally(ex -> "Error: " + ex.getMessage());

        System.out.println(result.get());
        System.out.println("Time: " + (System.currentTimeMillis() - start) + "ms");
    }
}
```

---

## Spring Boot Connection
- `@Async` methods return `CompletableFuture<T>` in Spring
- Calling multiple microservices in parallel using `thenCombine` / `allOf`
- Spring WebFlux is the reactive alternative (Mono/Flux) for even more async patterns
- `CompletableFuture.supplyAsync` with Spring's `TaskExecutor` is the standard pattern

---

## Key Takeaways
- `supplyAsync` — async with result; `runAsync` — async without result
- `thenApply` — transform; `thenAccept` — consume; `thenRun` — trigger after
- `thenCompose` — chain dependent futures (flatMap); `thenCombine` — combine two parallel futures
- `allOf` — wait for all; `anyOf` — wait for first
- `exceptionally` — fallback on error; `handle` — process result or error
