# Day 33 — SOLID Review + Design Patterns Review
**Consolidation Day | Time: 30–45 mins**

---

## Today's Goal

Cement the 5 SOLID principles and 5 design patterns by applying them to a single realistic scenario — a notification system. This is the kind of refactoring you'll do in Spring Boot projects.

---

## The Scenario: Notification System

**Before (violates everything):**

```java
class Notifier {
    void notify(String type, String message, String recipient) {
        if (type.equals("EMAIL")) {
            // connect to SMTP
            // validate email format
            // compose email body
            // send email
            // log
        } else if (type.equals("SMS")) {
            // connect to SMS gateway
            // validate phone number
            // send SMS
            // log
        } else if (type.equals("PUSH")) {
            // connect to FCM
            // send push notification
            // log
        }
        // adding Slack requires modifying this class
    }
}
```

---

## Applying All SOLID Principles

### S — Single Responsibility

Each class has one job:

```java
class EmailSender    { void send(String to, String body) { } }  // only email
class SmsSender      { void send(String to, String body) { } }  // only SMS
class PushSender     { void send(String to, String body) { } }  // only push
class MessageLogger  { void log(String msg) { } }               // only logging
class MessageBuilder { String build(String template, Map<String, String> vars) { } } // only formatting
```

### O — Open/Closed

Open to extension via interface, closed to modification:

```java
interface NotificationChannel {
    void send(String recipient, String message);
}

class EmailChannel implements NotificationChannel {
    public void send(String recipient, String message) {
        System.out.println("Email to " + recipient + ": " + message);
    }
}

class SmsChannel implements NotificationChannel {
    public void send(String recipient, String message) {
        System.out.println("SMS to " + recipient + ": " + message);
    }
}

// Adding Slack? New class. No existing code changes.
class SlackChannel implements NotificationChannel {
    public void send(String recipient, String message) {
        System.out.println("Slack to " + recipient + ": " + message);
    }
}
```

### L — Liskov Substitution

All channels must honor the contract — send must actually send, not throw exceptions:

```java
// VIOLATION — MockChannel throws instead of sending
class MockChannel implements NotificationChannel {
    public void send(String r, String m) {
        throw new UnsupportedOperationException();  // breaks LSP
    }
}

// CORRECT — test implementation stores instead of sending
class RecordingChannel implements NotificationChannel {
    List<String> sent = new ArrayList<>();
    public void send(String r, String m) {
        sent.add(r + ": " + m);  // doesn't throw — honors contract
    }
}
```

### I — Interface Segregation

Split fat interfaces:

```java
// BAD — fat interface
interface FullNotifier {
    void send(String r, String m);
    void schedule(String r, String m, LocalDateTime when);
    void sendBulk(List<String> recipients, String m);
    void retry(String r, String m, int attempts);
    List<String> getDeliveryReport();
}

// GOOD — focused interfaces
interface Sender     { void send(String r, String m); }
interface Schedulable { void schedule(String r, String m, LocalDateTime when); }
interface BulkSender  { void sendBulk(List<String> recipients, String m); }
interface Reportable  { List<String> getDeliveryReport(); }

// EmailChannel implements only what it supports
class EmailChannel implements Sender, BulkSender {
    public void send(String r, String m) { /* ... */ }
    public void sendBulk(List<String> rs, String m) { rs.forEach(r -> send(r, m)); }
}
```

### D — Dependency Inversion

```java
class NotificationService {
    private final NotificationChannel channel;  // depends on abstraction
    private final MessageLogger logger;

    NotificationService(NotificationChannel channel, MessageLogger logger) {
        this.channel = channel;  // injected
        this.logger  = logger;
    }

    public void notify(String recipient, String message) {
        channel.send(recipient, message);
        logger.log("Sent to: " + recipient);
    }
}
```

---

## Applying Design Patterns

### 1. Singleton — Configuration

```java
class NotificationConfig {
    private static final NotificationConfig INSTANCE = new NotificationConfig();
    private String smtpHost = "smtp.gmail.com";
    private int smtpPort = 587;

    private NotificationConfig() { }

    public static NotificationConfig getInstance() { return INSTANCE; }
    public String getSmtpHost() { return smtpHost; }
}
```

### 2. Factory — Create Channels

```java
class ChannelFactory {
    public static NotificationChannel create(String type) {
        return switch (type.toUpperCase()) {
            case "EMAIL" -> new EmailChannel(NotificationConfig.getInstance());
            case "SMS"   -> new SmsChannel();
            case "PUSH"  -> new PushChannel();
            default      -> throw new IllegalArgumentException("Unknown channel: " + type);
        };
    }
}
```

### 3. Builder — Notification Object

```java
@Builder
class Notification {
    private final String recipient;
    private final String subject;
    private final String body;
    private final String channel;
    private final LocalDateTime scheduledAt;
    @Builder.Default private final int priority = 5;
}

// Usage
Notification n = Notification.builder()
    .recipient("alice@email.com")
    .subject("Order Confirmed")
    .body("Your order #1234 is confirmed")
    .channel("EMAIL")
    .priority(8)
    .build();
```

### 4. Strategy — Retry Strategy

```java
interface RetryStrategy {
    boolean shouldRetry(int attempt, Exception lastError);
}

class FixedRetry implements RetryStrategy {
    private final int maxAttempts;
    FixedRetry(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public boolean shouldRetry(int attempt, Exception e) { return attempt < maxAttempts; }
}

class ExponentialBackoffRetry implements RetryStrategy {
    public boolean shouldRetry(int attempt, Exception e) {
        if (attempt >= 3) return false;
        try { Thread.sleep((long) Math.pow(2, attempt) * 1000); } catch (Exception ex) {}
        return true;
    }
}
```

### 5. Observer — Delivery Events

```java
interface NotificationListener {
    void onSent(Notification n);
    void onFailed(Notification n, Exception e);
}

class AuditListener implements NotificationListener {
    public void onSent(Notification n)   { System.out.println("Audit: sent to " + n.getRecipient()); }
    public void onFailed(Notification n, Exception e) { System.out.println("Audit: failed for " + n.getRecipient()); }
}

class MetricsListener implements NotificationListener {
    AtomicInteger sentCount   = new AtomicInteger(0);
    AtomicInteger failedCount = new AtomicInteger(0);

    public void onSent(Notification n)   { sentCount.incrementAndGet(); }
    public void onFailed(Notification n, Exception e) { failedCount.incrementAndGet(); }
}
```

---

## Complete Wired System

```java
class NotificationSystem {
    private final NotificationChannel channel;
    private final RetryStrategy retry;
    private final List<NotificationListener> listeners = new ArrayList<>();

    NotificationSystem(NotificationChannel channel, RetryStrategy retry) {
        this.channel = channel;
        this.retry = retry;
    }

    void addListener(NotificationListener l) { listeners.add(l); }

    void send(Notification n) {
        int attempt = 0;
        Exception lastError = null;
        while (true) {
            try {
                channel.send(n.getRecipient(), n.getBody());
                listeners.forEach(l -> l.onSent(n));
                return;
            } catch (Exception e) {
                lastError = e;
                if (!retry.shouldRetry(++attempt, e)) break;
            }
        }
        Exception finalError = lastError;
        listeners.forEach(l -> l.onFailed(n, finalError));
    }
}

// Wire it all up (in Spring Boot this is done via @Autowired)
NotificationChannel channel = ChannelFactory.create("EMAIL");
RetryStrategy retry = new FixedRetry(3);
NotificationSystem system = new NotificationSystem(channel, retry);
system.addListener(new AuditListener());
system.addListener(new MetricsListener());

Notification n = Notification.builder()
    .recipient("alice@email.com")
    .body("Hello Alice!")
    .channel("EMAIL")
    .build();
system.send(n);
```

---

## Today's Self-Check

| Principle / Pattern | Where Used Above |
|---------------------|-----------------|
| SRP | Each class: EmailSender, Logger, Builder |
| OCP | NotificationChannel interface + new channel = new class |
| LSP | RecordingChannel works where NotificationChannel expected |
| ISP | Sender, BulkSender, Schedulable — focused interfaces |
| DIP | NotificationService gets channel injected, doesn't create |
| Singleton | NotificationConfig |
| Factory | ChannelFactory.create() |
| Builder | Notification.builder() |
| Strategy | RetryStrategy — swap retry logic |
| Observer | NotificationListener — audit, metrics decoupled |

---

## Key Takeaways
- SOLID principles work together — apply all 5 to a single design
- Design patterns implement specific SOLID principles
- Builder + Factory + DIP = clean Spring Boot service construction
- Observer = Spring's `@EventListener` pattern
- Strategy = Spring's `PasswordEncoder`, `MessageConverter`, etc.
