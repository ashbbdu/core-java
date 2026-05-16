# Day 2 — throw vs throws & Exception Propagation
**Phase 4 | Time: 30–45 mins**

---

## 1. throw vs throws

These two look similar but do completely different things.

### `throw` — actually throws an exception right now

```java
public void validateAge(int age) {
    if (age < 0) {
        throw new IllegalArgumentException("Age cannot be negative: " + age);
        // execution stops here and exception is thrown
    }
    System.out.println("Valid age: " + age);
}
```

- Used inside a method body
- Throws an exception object
- Execution stops at `throw`

### `throws` — declares that a method MAY throw an exception

```java
public void readFile(String path) throws IOException, FileNotFoundException {
    FileReader fr = new FileReader(path);  // may throw IOException
    // ...
}
```

- Used in method signature
- Tells the caller "handle this or pass it on"
- Required only for **checked** exceptions

---

## 2. Checked vs Unchecked Exceptions

This is one of the most important concepts in Java exception handling.

### Checked Exceptions
- Must be either caught (`try-catch`) or declared (`throws`)
- Compiler enforces this — your code won't compile otherwise
- Represent **recoverable** situations the caller should handle

```java
// COMPILE ERROR — IOException is checked, must handle it
public void openFile(String path) {
    FileReader fr = new FileReader(path);  // ❌ won't compile
}

// OPTION 1: catch it
public void openFile(String path) {
    try {
        FileReader fr = new FileReader(path);
    } catch (IOException e) {
        System.out.println("File not found");
    }
}

// OPTION 2: declare it — pass responsibility to caller
public void openFile(String path) throws IOException {
    FileReader fr = new FileReader(path);
}
```

**Common checked exceptions:**
- `IOException`, `FileNotFoundException`
- `SQLException`
- `ClassNotFoundException`

### Unchecked Exceptions (RuntimeException)
- Compiler does NOT force you to handle them
- Represent **programming errors** — bugs in your logic
- Extend `RuntimeException`

```java
// No compile error — NullPointerException is unchecked
public void process(String s) {
    System.out.println(s.length());  // throws NPE if s is null — but no forced handling
}
```

**Common unchecked exceptions:**
- `NullPointerException`
- `ArrayIndexOutOfBoundsException`
- `ArithmeticException`
- `IllegalArgumentException`
- `IllegalStateException`

---

## 3. Exception Propagation

When an exception is thrown and not caught, it **propagates up the call stack** to the caller.

```java
public class PropagationExample {

    public static void methodC() {
        int result = 10 / 0;  // throws ArithmeticException here
    }

    public static void methodB() {
        methodC();  // exception propagates to here
    }

    public static void methodA() {
        methodB();  // exception propagates to here
    }

    public static void main(String[] args) {
        try {
            methodA();  // catch it at the top level
        } catch (ArithmeticException e) {
            System.out.println("Caught in main: " + e.getMessage());
        }
    }
}
```

**Stack trace shows the propagation path:**
```
Exception in thread "main" java.lang.ArithmeticException: / by zero
    at PropagationExample.methodC(PropagationExample.java:4)
    at PropagationExample.methodB(PropagationExample.java:8)
    at PropagationExample.methodA(PropagationExample.java:12)
    at PropagationExample.main(PropagationExample.java:17)
```

Read stack traces **bottom to top** for call order, **top to bottom** for where error started.

---

## 4. Re-throwing Exceptions

Sometimes you catch, log, then rethrow:

```java
public void processOrder(Order order) throws OrderException {
    try {
        // complex processing
        paymentService.charge(order);
    } catch (PaymentException e) {
        // log it
        logger.error("Payment failed for order: " + order.getId(), e);
        // wrap and rethrow with more context
        throw new OrderException("Order processing failed: " + order.getId(), e);
    }
}
```

**Wrapping exceptions** (also called exception chaining):
```java
throw new RuntimeException("Higher level message", originalException);
// the original cause is preserved and visible in the stack trace
```

---

## 5. Exception getMessage() and getCause()

```java
try {
    Integer.parseInt("abc");
} catch (NumberFormatException e) {
    System.out.println(e.getMessage());          // For input string: "abc"
    System.out.println(e.getClass().getName());  // java.lang.NumberFormatException
    e.printStackTrace();                          // full stack trace to console
}
```

---

## 6. Best Practices

```java
// BAD — swallowing exception
try {
    riskyMethod();
} catch (Exception e) {
    // empty catch — never do this!
}

// BAD — catching Exception (too broad)
catch (Exception e) { }

// GOOD — catch specific exception
catch (IllegalArgumentException e) {
    log.error("Invalid argument", e);
}

// GOOD — throw with context
throw new IllegalArgumentException("userId must be positive, got: " + userId);
```

---

## Today's Practice (10 mins)

Write a `BankAccount` class with a `withdraw(double amount)` method that:
- Throws `IllegalArgumentException` if amount <= 0
- Throws `IllegalStateException` if amount > balance
- Otherwise deducts and prints new balance

```java
public class BankAccount {
    private double balance;

    public BankAccount(double initialBalance) {
        this.balance = initialBalance;
    }

    public void withdraw(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive, got: " + amount);
        }
        if (amount > balance) {
            throw new IllegalStateException(
                "Insufficient funds. Balance: " + balance + ", Requested: " + amount);
        }
        balance -= amount;
        System.out.println("Withdrawn: " + amount + " | New balance: " + balance);
    }

    public static void main(String[] args) {
        BankAccount account = new BankAccount(1000.0);

        try {
            account.withdraw(200);   // works
            account.withdraw(-50);   // IllegalArgumentException
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        try {
            account.withdraw(5000);  // IllegalStateException
        } catch (IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
```

---

## Spring Boot Connection
- Spring services use `throw new ResourceNotFoundException(...)` for 404s
- `@Transactional` catches `RuntimeException` to rollback — use unchecked in services
- Spring's `ResponseStatusException` uses `throw` to send HTTP status codes
- `throws` in repository interfaces declares `DataAccessException`

---

## Key Takeaways
- `throw` = fires exception NOW; `throws` = declares possibility in signature
- Checked = compiler enforced (must catch or declare); Unchecked = optional
- Propagation = exception bubbles up the call stack
- Always include a meaningful message when throwing
- Never swallow exceptions with empty catch blocks
