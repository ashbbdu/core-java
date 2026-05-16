# Day 14 — Callable, Future & ExecutorService
**Phase 6 | Time: 30–45 mins**

---

## Limitations of Runnable

`Runnable` cannot:
- Return a value
- Throw checked exceptions

`Callable` solves both.

---

## 1. Callable\<V\>

```java
import java.util.concurrent.Callable;

// Callable<V> — returns V, can throw Exception
Callable<Integer> task = () -> {
    Thread.sleep(1000);   // can throw InterruptedException — no try-catch needed!
    return 42;
};
```

```java
// Real use case
Callable<List<User>> fetchUsers = () -> {
    // simulate DB call
    Thread.sleep(500);
    return Arrays.asList(new User("Alice"), new User("Bob"));
};
```

---

## 2. Future\<V\>

A `Future` is a placeholder for a result that's not yet available.
Submitting a `Callable` gives you a `Future`.

```java
import java.util.concurrent.*;

ExecutorService executor = Executors.newSingleThreadExecutor();

Future<Integer> future = executor.submit(() -> {
    Thread.sleep(1000);
    return 42;
});

// Do other work while the task runs in background...
System.out.println("Task submitted, doing other work...");

// Block and get the result when needed
Integer result = future.get();  // waits until done
System.out.println("Result: " + result);  // 42

executor.shutdown();
```

### Future Methods

```java
future.get();                      // block until done, returns result
future.get(2, TimeUnit.SECONDS);   // block max 2 seconds, throws TimeoutException
future.isDone();                   // true if completed (normally or via exception)
future.isCancelled();              // true if cancelled
future.cancel(true);               // attempt to cancel (true = interrupt if running)
```

---

## 3. ExecutorService — Thread Pool Management

Instead of manually creating threads, use `ExecutorService` — it manages a pool of reusable threads.

```
Without pool:  new Thread → run → die → new Thread → run → die  (expensive!)
With pool:     Thread1 → task → idle → task → idle → task...   (reused!)
```

### Creating Thread Pools

```java
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

// Fixed thread pool — always N threads
ExecutorService fixed = Executors.newFixedThreadPool(4);

// Single thread — one thread, sequential execution
ExecutorService single = Executors.newSingleThreadExecutor();

// Cached thread pool — creates new threads as needed, reuses idle ones
ExecutorService cached = Executors.newCachedThreadPool();

// Scheduled pool — for delayed/repeated tasks
ScheduledExecutorService scheduled = Executors.newScheduledThreadPool(2);
```

---

## 4. submit() and execute()

```java
ExecutorService executor = Executors.newFixedThreadPool(3);

// execute() — for Runnable (no return value)
executor.execute(() -> System.out.println("Fire and forget"));

// submit() — for Runnable or Callable, returns Future
Future<?> rFuture = executor.submit(() -> System.out.println("Runnable"));
Future<String> cFuture = executor.submit(() -> "Result from Callable");

String result = cFuture.get();
System.out.println(result);  // Result from Callable
```

---

## 5. Submitting Multiple Tasks

```java
ExecutorService executor = Executors.newFixedThreadPool(3);

List<Callable<String>> tasks = Arrays.asList(
    () -> "Task 1 done",
    () -> "Task 2 done",
    () -> "Task 3 done"
);

// invokeAll — submit all, wait for all to complete
List<Future<String>> futures = executor.invokeAll(tasks);
for (Future<String> f : futures) {
    System.out.println(f.get());
}

// invokeAny — return result of the first one to complete
String first = executor.invokeAny(tasks);
System.out.println("First: " + first);

executor.shutdown();
```

---

## 6. Proper Shutdown

Always shut down executors to release threads:

```java
executor.shutdown();               // no new tasks, wait for existing to finish
executor.awaitTermination(10, TimeUnit.SECONDS);  // wait max 10s

// Force shutdown (if graceful takes too long)
executor.shutdownNow();            // interrupts running tasks
```

---

## 7. Full Example — Parallel Data Fetching

```java
public class ParallelFetch {
    public static void main(String[] args) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(3);

        // Simulate fetching from 3 different services
        Callable<String> fetchUser   = () -> { Thread.sleep(500); return "UserService: Alice"; };
        Callable<String> fetchOrders = () -> { Thread.sleep(300); return "OrderService: 5 orders"; };
        Callable<String> fetchStock  = () -> { Thread.sleep(400); return "StockService: In stock"; };

        Future<String> userFuture   = executor.submit(fetchUser);
        Future<String> orderFuture  = executor.submit(fetchOrders);
        Future<String> stockFuture  = executor.submit(fetchStock);

        // All 3 run in parallel — total time ~500ms, not 1200ms
        System.out.println(userFuture.get());
        System.out.println(orderFuture.get());
        System.out.println(stockFuture.get());

        executor.shutdown();
    }
}
```

---

## 8. Exception Handling with Future

If a Callable throws, the exception is wrapped and rethrown when you call `get()`:

```java
Future<Integer> future = executor.submit(() -> {
    throw new RuntimeException("Task failed!");
});

try {
    Integer result = future.get();
} catch (ExecutionException e) {
    Throwable cause = e.getCause();  // the original exception
    System.out.println("Task threw: " + cause.getMessage());
} catch (InterruptedException e) {
    Thread.currentThread().interrupt();
}
```

---

## Today's Practice (10 mins)

```java
public class CalculatorPool {
    public static void main(String[] args) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(4);

        // Submit 5 tasks, each computing square of a number
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            final int num = i;
            futures.add(executor.submit(() -> {
                Thread.sleep(200);  // simulate work
                return num * num;
            }));
        }

        // Collect results
        for (Future<Integer> f : futures) {
            System.out.println("Square: " + f.get());
        }

        executor.shutdown();
        System.out.println("All done");
    }
}
// Square: 1
// Square: 4
// Square: 9
// Square: 16
// Square: 25
```

---

## Spring Boot Connection
- `@Async` internally uses an `ExecutorService` (Spring's `ThreadPoolTaskExecutor`)
- Methods annotated with `@Async` return `Future<T>` or `CompletableFuture<T>`
- Spring Boot auto-configures a thread pool via `spring.task.execution.*` properties
- Parallel REST calls (e.g., fetching from multiple microservices) use this pattern

---

## Key Takeaways
- `Callable<V>` = like Runnable but returns a value and can throw exceptions
- `Future<V>` = handle for a pending result; call `get()` to block and retrieve
- `ExecutorService` manages a thread pool — don't create threads manually
- `submit()` returns Future; `execute()` is fire-and-forget
- Always call `shutdown()` on executor when done
- Exceptions in tasks are wrapped in `ExecutionException` on `get()`
