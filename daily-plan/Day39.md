# Day 39 — Full Integration: Multithreading + CompletableFuture
**Integration Day | Time: 30–45 mins**

---

## Today's Goal

Apply multithreading concepts to a realistic API aggregation scenario — the kind of thing you write when your Spring Boot service calls multiple microservices or external APIs.

---

## Scenario: Product Detail Aggregator

A product detail page needs data from 3 separate services:
1. **Product Service** — basic product info
2. **Review Service** — customer reviews and rating
3. **Inventory Service** — stock levels and warehouse info

Calling them sequentially: 500ms + 300ms + 400ms = **1200ms**  
Calling them in parallel: max(500, 300, 400) = **~500ms**

---

## Setup: Mock Services

```java
import java.util.concurrent.*;
import java.util.*;
import java.time.*;

// Domain models
record ProductInfo(Long id, String name, String description, double price) {}
record ReviewSummary(Long productId, double avgRating, int totalReviews, List<String> topReviews) {}
record InventoryInfo(Long productId, int quantity, String warehouse, LocalDate nextRestock) {}
record ProductDetail(ProductInfo product, ReviewSummary reviews, InventoryInfo inventory) {}

// Mock external services (simulate network delay)
class ProductService {
    public ProductInfo getProduct(Long id) {
        sleep(500);
        return new ProductInfo(id, "Laptop Pro X", "High performance laptop", 75000.0);
    }
}

class ReviewService {
    public ReviewSummary getReviews(Long productId) {
        sleep(300);
        return new ReviewSummary(productId, 4.5, 128,
            List.of("Great product!", "Worth the price", "Excellent performance"));
    }
}

class InventoryService {
    public InventoryInfo getInventory(Long productId) {
        sleep(400);
        return new InventoryInfo(productId, 15, "Delhi Warehouse",
            LocalDate.now().plusDays(7));
    }
}
```

---

## Version 1: Sequential (Slow)

```java
public class SequentialAggregator {
    private final ProductService productService = new ProductService();
    private final ReviewService reviewService = new ReviewService();
    private final InventoryService inventoryService = new InventoryService();

    public ProductDetail getDetail(Long productId) {
        long start = System.currentTimeMillis();

        ProductInfo product    = productService.getProduct(productId);   // 500ms
        ReviewSummary reviews  = reviewService.getReviews(productId);    // 300ms
        InventoryInfo inventory = inventoryService.getInventory(productId); // 400ms

        System.out.println("Sequential time: " + (System.currentTimeMillis() - start) + "ms");
        // ~1200ms
        return new ProductDetail(product, reviews, inventory);
    }
}
```

---

## Version 2: Parallel with CompletableFuture (Fast)

```java
public class ParallelAggregator {
    private final ProductService productService = new ProductService();
    private final ReviewService reviewService = new ReviewService();
    private final InventoryService inventoryService = new InventoryService();
    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    public ProductDetail getDetail(Long productId) throws Exception {
        long start = System.currentTimeMillis();

        // Start all three calls simultaneously
        CompletableFuture<ProductInfo>   productFuture    = CompletableFuture.supplyAsync(
            () -> productService.getProduct(productId), executor);

        CompletableFuture<ReviewSummary> reviewsFuture    = CompletableFuture.supplyAsync(
            () -> reviewService.getReviews(productId), executor);

        CompletableFuture<InventoryInfo> inventoryFuture  = CompletableFuture.supplyAsync(
            () -> inventoryService.getInventory(productId), executor);

        // Wait for all to complete
        CompletableFuture.allOf(productFuture, reviewsFuture, inventoryFuture).get();

        System.out.println("Parallel time: " + (System.currentTimeMillis() - start) + "ms");
        // ~500ms (max of 500, 300, 400)

        return new ProductDetail(
            productFuture.get(),
            reviewsFuture.get(),
            inventoryFuture.get()
        );
    }

    public void shutdown() { executor.shutdown(); }
}
```

---

## Version 3: With Timeout and Fallback

```java
public class ResilientAggregator {
    private final ProductService productService = new ProductService();
    private final ReviewService reviewService = new ReviewService();
    private final InventoryService inventoryService = new InventoryService();

    public ProductDetail getDetailWithFallback(Long productId) throws Exception {

        // Product is mandatory — throw if it fails
        CompletableFuture<ProductInfo> productFuture = CompletableFuture
            .supplyAsync(() -> productService.getProduct(productId))
            .orTimeout(2, TimeUnit.SECONDS);  // fail fast if > 2s

        // Reviews are optional — use default if service is slow or fails
        CompletableFuture<ReviewSummary> reviewsFuture = CompletableFuture
            .supplyAsync(() -> reviewService.getReviews(productId))
            .completeOnTimeout(
                new ReviewSummary(productId, 0.0, 0, List.of("No reviews yet")),
                1, TimeUnit.SECONDS)  // use default after 1s
            .exceptionally(ex -> new ReviewSummary(productId, 0.0, 0, List.of()));

        // Inventory is optional — "unknown" if unavailable
        CompletableFuture<InventoryInfo> inventoryFuture = CompletableFuture
            .supplyAsync(() -> inventoryService.getInventory(productId))
            .completeOnTimeout(
                new InventoryInfo(productId, -1, "Unknown", null),
                1500, TimeUnit.MILLISECONDS)
            .exceptionally(ex -> new InventoryInfo(productId, -1, "Unavailable", null));

        CompletableFuture.allOf(productFuture, reviewsFuture, inventoryFuture).get();

        return new ProductDetail(
            productFuture.get(),
            reviewsFuture.get(),
            inventoryFuture.get()
        );
    }
}
```

---

## Version 4: Process Multiple Products in Parallel

```java
public class BulkAggregator {
    private final ParallelAggregator aggregator = new ParallelAggregator();

    public List<ProductDetail> getMultipleDetails(List<Long> productIds) throws Exception {
        // Fire all product detail requests in parallel
        List<CompletableFuture<ProductDetail>> futures = productIds.stream()
            .map(id -> CompletableFuture.supplyAsync(() -> {
                try { return aggregator.getDetail(id); }
                catch (Exception e) { throw new RuntimeException("Failed for product: " + id, e); }
            }))
            .collect(Collectors.toList());

        // Wait for all
        CompletableFuture<Void> all = CompletableFuture.allOf(
            futures.toArray(new CompletableFuture[0]));
        all.get(10, TimeUnit.SECONDS);  // overall timeout

        return futures.stream()
            .map(f -> { try { return f.get(); } catch (Exception e) { throw new RuntimeException(e); } })
            .collect(Collectors.toList());
    }
}
```

---

## Thread Safety Review: Shared Counter

```java
class RequestStats {
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong failedRequests = new AtomicLong(0);
    private final ConcurrentHashMap<String, AtomicLong> requestsByEndpoint = new ConcurrentHashMap<>();

    public void recordRequest(String endpoint) {
        totalRequests.incrementAndGet();
        requestsByEndpoint.computeIfAbsent(endpoint, k -> new AtomicLong(0))
            .incrementAndGet();
    }

    public void recordFailure() {
        failedRequests.incrementAndGet();
    }

    public void printStats() {
        System.out.println("Total: " + totalRequests.get());
        System.out.println("Failed: " + failedRequests.get());
        requestsByEndpoint.forEach((endpoint, count) ->
            System.out.println("  " + endpoint + ": " + count.get()));
    }
}
```

---

## Today's Practice (15 mins)

Simulate fetching a user's dashboard that needs data from 3 sources:

```java
public class DashboardDemo {
    static String fetchProfile(String userId)    { sleep(400); return "Profile[" + userId + "]"; }
    static List<String> fetchOrders(String userId)  { sleep(300); return List.of("O1", "O2"); }
    static double fetchWalletBalance(String userId) { sleep(500); return 1500.0; }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public static void main(String[] args) throws Exception {
        String userId = "U123";
        long start = System.currentTimeMillis();

        CompletableFuture<String>       profileFuture  = CompletableFuture.supplyAsync(() -> fetchProfile(userId));
        CompletableFuture<List<String>> ordersFuture   = CompletableFuture.supplyAsync(() -> fetchOrders(userId));
        CompletableFuture<Double>       balanceFuture  = CompletableFuture.supplyAsync(() -> fetchWalletBalance(userId));

        CompletableFuture.allOf(profileFuture, ordersFuture, balanceFuture).get();

        System.out.println("Profile: " + profileFuture.get());
        System.out.println("Orders: " + ordersFuture.get());
        System.out.println("Balance: Rs" + balanceFuture.get());
        System.out.println("Total time: " + (System.currentTimeMillis() - start) + "ms");
        // ~500ms, not 1200ms
    }
}
```

---

## Key Takeaways
- `CompletableFuture.supplyAsync()` + `allOf()` = parallel calls; time = max, not sum
- `orTimeout()` = throw `TimeoutException` after N time
- `completeOnTimeout()` = return default after N time (graceful degradation)
- `exceptionally()` = fallback value on exception
- `AtomicLong` + `ConcurrentHashMap` = thread-safe metrics without locks
- This pattern is used in every microservices-based Spring Boot application
