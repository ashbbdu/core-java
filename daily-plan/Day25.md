# Day 25 — Design Pattern: Observer
**Phase 8 | Time: 30–45 mins**

---

## What is the Observer Pattern?

**Define a one-to-many dependency between objects so that when one object changes state, all its dependents are notified automatically.**

Also called: **Publish-Subscribe** or **Event-Driven** pattern.

```
Subject (Publisher) ← knows about → Observer (Subscriber)
When subject changes → notifies all observers
```

---

## 1. Manual Observer Pattern

```java
// Observer interface — what observers must implement
interface Observer {
    void update(String eventType, Object data);
}

// Subject — manages observers, notifies them on state change
class Subject {
    private List<Observer> observers = new ArrayList<>();
    private String state;

    public void addObserver(Observer o)    { observers.add(o); }
    public void removeObserver(Observer o) { observers.remove(o); }

    private void notifyObservers(String eventType) {
        for (Observer o : observers) {
            o.update(eventType, state);
        }
    }

    public void setState(String newState) {
        this.state = newState;
        notifyObservers("STATE_CHANGED");  // auto-notify on change
    }
}

// Concrete observers
class LogObserver implements Observer {
    @Override
    public void update(String eventType, Object data) {
        System.out.println("[LOG] Event: " + eventType + " | Data: " + data);
    }
}

class EmailObserver implements Observer {
    @Override
    public void update(String eventType, Object data) {
        System.out.println("[EMAIL] Sending email about: " + eventType);
    }
}

class AuditObserver implements Observer {
    @Override
    public void update(String eventType, Object data) {
        System.out.println("[AUDIT] Recording event: " + eventType + " at " + LocalDateTime.now());
    }
}

// Usage
Subject subject = new Subject();
subject.addObserver(new LogObserver());
subject.addObserver(new EmailObserver());
subject.addObserver(new AuditObserver());

subject.setState("ACTIVE");   // triggers all three observers
subject.setState("INACTIVE"); // triggers all three observers again
```

---

## 2. Real Example: Order Status Changes

```java
interface OrderObserver {
    void onOrderStatusChanged(Order order, String oldStatus, String newStatus);
}

class Order {
    private Long id;
    private String status;
    private List<OrderObserver> observers = new ArrayList<>();

    Order(Long id) { this.id = id; this.status = "PENDING"; }

    public void addObserver(OrderObserver o)    { observers.add(o); }
    public void removeObserver(OrderObserver o) { observers.remove(o); }

    public void setStatus(String newStatus) {
        String oldStatus = this.status;
        this.status = newStatus;
        observers.forEach(o -> o.onOrderStatusChanged(this, oldStatus, newStatus));
    }

    public Long getId() { return id; }
    public String getStatus() { return status; }
}

class OrderEmailNotifier implements OrderObserver {
    public void onOrderStatusChanged(Order order, String oldStatus, String newStatus) {
        System.out.println("Email: Order #" + order.getId() +
            " changed from " + oldStatus + " to " + newStatus);
    }
}

class InventoryUpdater implements OrderObserver {
    public void onOrderStatusChanged(Order order, String oldStatus, String newStatus) {
        if ("CONFIRMED".equals(newStatus)) {
            System.out.println("Inventory: Reserving stock for order " + order.getId());
        } else if ("CANCELLED".equals(newStatus)) {
            System.out.println("Inventory: Releasing stock for order " + order.getId());
        }
    }
}

class OrderAuditLogger implements OrderObserver {
    public void onOrderStatusChanged(Order order, String oldStatus, String newStatus) {
        System.out.println("Audit: " + LocalDateTime.now() +
            " - Order " + order.getId() + " : " + oldStatus + " → " + newStatus);
    }
}

// Usage
Order order = new Order(101L);
order.addObserver(new OrderEmailNotifier());
order.addObserver(new InventoryUpdater());
order.addObserver(new OrderAuditLogger());

order.setStatus("CONFIRMED");  // triggers email + inventory reservation + audit
order.setStatus("SHIPPED");    // triggers email + audit
order.setStatus("DELIVERED");  // triggers all
```

---

## 3. Observer with Lambdas (Functional Style)

```java
class EventBus {
    private Map<String, List<Consumer<Object>>> listeners = new HashMap<>();

    public void on(String event, Consumer<Object> handler) {
        listeners.computeIfAbsent(event, k -> new ArrayList<>()).add(handler);
    }

    public void emit(String event, Object data) {
        listeners.getOrDefault(event, Collections.emptyList())
            .forEach(handler -> handler.accept(data));
    }
}

// Usage — no Observer class needed, just lambdas
EventBus bus = new EventBus();

bus.on("ORDER_PLACED", data -> System.out.println("Email sent for: " + data));
bus.on("ORDER_PLACED", data -> System.out.println("Inventory updated for: " + data));
bus.on("USER_CREATED", data -> System.out.println("Welcome email to: " + data));

bus.emit("ORDER_PLACED", "Order#123");
bus.emit("USER_CREATED", "Alice");
```

---

## 4. Observer in Spring Boot

Spring's event system is a built-in Observer implementation:

```java
// Step 1: Define the event (data carrier)
public class OrderPlacedEvent extends ApplicationEvent {
    private final Order order;

    public OrderPlacedEvent(Object source, Order order) {
        super(source);
        this.order = order;
    }

    public Order getOrder() { return order; }
}

// Step 2: Publish the event from service
@Service
public class OrderService {
    private final ApplicationEventPublisher eventPublisher;

    OrderService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public Order placeOrder(OrderRequest request) {
        Order order = createOrder(request);
        // ... save to DB ...

        // publish event — all listeners notified
        eventPublisher.publishEvent(new OrderPlacedEvent(this, order));
        return order;
    }
}

// Step 3: Listeners (Observers) — in different classes, completely decoupled
@Component
public class OrderEmailListener {
    @EventListener
    public void handleOrderPlaced(OrderPlacedEvent event) {
        System.out.println("Sending email for order: " + event.getOrder().getId());
    }
}

@Component
public class InventoryListener {
    @EventListener
    public void handleOrderPlaced(OrderPlacedEvent event) {
        System.out.println("Reserving stock for: " + event.getOrder().getId());
    }
}

// Async listener — runs in separate thread
@Component
public class AuditListener {
    @EventListener
    @Async
    public void handleOrderPlaced(OrderPlacedEvent event) {
        System.out.println("Auditing order: " + event.getOrder().getId());
    }
}
```

**Advantages of Spring's event system:**
- Completely decoupled — `OrderService` doesn't know about email, inventory, audit
- Easy to add new listeners without changing existing code (OCP)
- Listeners can be `@Async` for non-blocking operation
- Testable individually

---

## Today's Practice (10 mins)

Implement a stock price monitor:

```java
interface StockObserver {
    void onPriceChange(String symbol, double oldPrice, double newPrice);
}

class Stock {
    private String symbol;
    private double price;
    private List<StockObserver> observers = new ArrayList<>();

    Stock(String symbol, double price) {
        this.symbol = symbol;
        this.price = price;
    }

    void addObserver(StockObserver o)    { observers.add(o); }
    void removeObserver(StockObserver o) { observers.remove(o); }

    void setPrice(double newPrice) {
        double old = this.price;
        this.price = newPrice;
        observers.forEach(o -> o.onPriceChange(symbol, old, newPrice));
    }
}

// Test
Stock apple = new Stock("AAPL", 150.0);
apple.addObserver((sym, old, newP) -> System.out.println("Alert: " + sym + " " + old + " → " + newP));
apple.addObserver((sym, old, newP) -> {
    if (newP < old * 0.95) System.out.println("DROP ALERT! " + sym + " fell > 5%");
});

apple.setPrice(148.0);  // Alert fires
apple.setPrice(140.0);  // Both fire (5% drop)
```

---

## Key Takeaways
- Observer = one publisher, many subscribers; publisher doesn't know subscribers
- Decouples event source from event handlers
- Spring's `ApplicationEventPublisher` + `@EventListener` IS the Observer pattern
- `@Async` on listeners = non-blocking event handling
- OCP-friendly: add new observers without touching the subject/publisher
