# Day 38 — Full Integration: Exception + Stream + Optional
**Integration Day | Time: 30–45 mins**

---

## Today's Goal

Build a complete service layer that uses all three pillars together:
- **Exception Handling** for clean error propagation
- **Streams** for collection processing
- **Optional** for null-safe access

This mimics exactly what you write in Spring Boot services.

---

## Setup: Domain Classes

```java
// Domain
record Product(Long id, String name, String category, double price, int stock) {}
record OrderItem(Long productId, int quantity) {}
record Order(Long id, String customerId, List<OrderItem> items) {}

// DTOs
record ProductSummary(Long id, String name, double price, boolean inStock) {}
record OrderSummary(Long orderId, String customerId, double total, int itemCount) {}

// Custom Exceptions
class ProductNotFoundException extends RuntimeException {
    ProductNotFoundException(Long id) { super("Product not found: " + id); }
}

class InsufficientStockException extends RuntimeException {
    InsufficientStockException(Long productId, int available, int requested) {
        super(String.format("Product %d: requested %d, available %d",
            productId, requested, available));
    }
}

class InvalidOrderException extends RuntimeException {
    InvalidOrderException(String reason) { super("Invalid order: " + reason); }
}
```

---

## The Service Layer

```java
public class EcommerceService {

    // Simulated data store
    private final Map<Long, Product> products = new HashMap<>();
    private final Map<Long, Order> orders = new HashMap<>();
    private long nextOrderId = 1;

    public EcommerceService() {
        products.put(1L, new Product(1L, "Laptop",  "Electronics", 75000.0, 10));
        products.put(2L, new Product(2L, "Phone",   "Electronics", 25000.0, 0));
        products.put(3L, new Product(3L, "Desk",    "Furniture",   15000.0, 5));
        products.put(4L, new Product(4L, "Chair",   "Furniture",   8000.0,  3));
        products.put(5L, new Product(5L, "Headset", "Electronics", 3000.0,  20));
    }

    // ---- Product Methods ----

    public Optional<Product> findProduct(Long id) {
        return Optional.ofNullable(products.get(id));
    }

    public Product getProduct(Long id) {
        return findProduct(id)
            .orElseThrow(() -> new ProductNotFoundException(id));
    }

    public List<ProductSummary> getProductsByCategory(String category) {
        return products.values().stream()
            .filter(p -> category.equalsIgnoreCase(p.category()))
            .map(p -> new ProductSummary(p.id(), p.name(), p.price(), p.stock() > 0))
            .sorted(Comparator.comparingDouble(ProductSummary::price))
            .collect(Collectors.toList());
    }

    public List<ProductSummary> getAvailableProducts() {
        return products.values().stream()
            .filter(p -> p.stock() > 0)
            .map(p -> new ProductSummary(p.id(), p.name(), p.price(), true))
            .collect(Collectors.toList());
    }

    public Map<String, Long> getProductCountByCategory() {
        return products.values().stream()
            .collect(Collectors.groupingBy(Product::category, Collectors.counting()));
    }

    public Map<String, Double> getAvgPriceByCategory() {
        return products.values().stream()
            .collect(Collectors.groupingBy(
                Product::category,
                Collectors.averagingDouble(Product::price)));
    }

    // ---- Order Methods ----

    public Order placeOrder(String customerId, List<OrderItem> items) {
        // Validate
        if (customerId == null || customerId.isBlank())
            throw new InvalidOrderException("customerId is required");
        if (items == null || items.isEmpty())
            throw new InvalidOrderException("order must have at least one item");

        // Check all products exist and have stock
        items.forEach(item -> {
            Product product = getProduct(item.productId());  // throws if not found
            if (product.stock() < item.quantity()) {
                throw new InsufficientStockException(
                    item.productId(), product.stock(), item.quantity());
            }
        });

        Order order = new Order(nextOrderId++, customerId, items);
        orders.put(order.id(), order);
        return order;
    }

    public double calculateOrderTotal(Order order) {
        return order.items().stream()
            .mapToDouble(item -> {
                Product p = getProduct(item.productId());
                return p.price() * item.quantity();
            })
            .sum();
    }

    public List<OrderSummary> getOrdersByCustomer(String customerId) {
        return orders.values().stream()
            .filter(o -> customerId.equals(o.customerId()))
            .map(o -> new OrderSummary(
                o.id(),
                o.customerId(),
                calculateOrderTotal(o),
                o.items().stream().mapToInt(OrderItem::quantity).sum()))
            .sorted(Comparator.comparingLong(OrderSummary::orderId))
            .collect(Collectors.toList());
    }

    public Optional<Order> findOrder(Long id) {
        return Optional.ofNullable(orders.get(id));
    }

    // ---- Analytics ----

    public Map<String, Double> revenueByCategory() {
        return orders.values().stream()
            .flatMap(o -> o.items().stream())
            .collect(Collectors.groupingBy(
                item -> getProduct(item.productId()).category(),
                Collectors.summingDouble(item ->
                    getProduct(item.productId()).price() * item.quantity())));
    }

    public List<ProductSummary> getLowStockProducts(int threshold) {
        return products.values().stream()
            .filter(p -> p.stock() > 0 && p.stock() <= threshold)
            .map(p -> new ProductSummary(p.id(), p.name(), p.price(), true))
            .collect(Collectors.toList());
    }
}
```

---

## Testing the Service

```java
public class EcommerceTest {
    public static void main(String[] args) {
        EcommerceService service = new EcommerceService();

        // 1. Get products by category
        System.out.println("=== Electronics ===");
        service.getProductsByCategory("Electronics")
            .forEach(p -> System.out.printf("  %s: Rs%.0f (%s)%n",
                p.name(), p.price(), p.inStock() ? "In Stock" : "Out of Stock"));

        // 2. Category stats
        System.out.println("\n=== Category Stats ===");
        service.getProductCountByCategory()
            .forEach((cat, count) -> System.out.println("  " + cat + ": " + count + " products"));

        service.getAvgPriceByCategory()
            .forEach((cat, avg) -> System.out.printf("  %s avg: Rs%.0f%n", cat, avg));

        // 3. Place a valid order
        System.out.println("\n=== Placing Order ===");
        Order order = service.placeOrder("C001", List.of(
            new OrderItem(1L, 1),  // Laptop x1
            new OrderItem(5L, 2)   // Headset x2
        ));
        System.out.println("Order placed: " + order.id());
        System.out.printf("Total: Rs%.0f%n", service.calculateOrderTotal(order));

        // 4. Try invalid order (out of stock)
        System.out.println("\n=== Out of Stock Order ===");
        try {
            service.placeOrder("C002", List.of(new OrderItem(2L, 1)));  // Phone — 0 stock
        } catch (InsufficientStockException e) {
            System.out.println("CAUGHT: " + e.getMessage());
        }

        // 5. Try product not found
        System.out.println("\n=== Not Found ===");
        try {
            service.getProduct(99L);
        } catch (ProductNotFoundException e) {
            System.out.println("CAUGHT: " + e.getMessage());
        }

        // 6. Optional usage
        String productName = service.findProduct(3L)
            .map(Product::name)
            .orElse("Unknown");
        System.out.println("\nFound: " + productName);  // Desk

        // 7. Low stock alert
        System.out.println("\n=== Low Stock (≤ 5) ===");
        service.getLowStockProducts(5)
            .forEach(p -> System.out.println("  " + p.name() + " (" + p.price() + ")"));
    }
}
```

---

## Patterns Used

| Feature | Where Used |
|---------|-----------|
| `filter()` | Products by category, by stock, customer orders |
| `map()` | Product → ProductSummary, Order → OrderSummary |
| `mapToDouble()` | Price × quantity totals |
| `flatMap()` | All items across all orders for analytics |
| `groupingBy()` | Category stats, revenue by category |
| `sorted()` | By price, by order ID |
| `Optional.ofNullable()` | Null-safe lookups |
| `orElseThrow()` | Domain exceptions from Optional |
| Custom exceptions | `ProductNotFoundException`, `InsufficientStockException` |
| Validation at start | `placeOrder` checks before any DB writes |

---

## Key Takeaways
- Exception + Stream + Optional form the core of every Spring Boot service method
- Validate eagerly, throw specific exceptions, let global handler format the response
- `orElseThrow()` in repository lookups is the standard pattern
- Streams for collection transformation; never mutate the source
- This code structure is exactly what a Spring Boot `@Service` class looks like
