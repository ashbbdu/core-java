# Day 15 — synchronized, volatile & Locks
**Phase 6 | Time: 30–45 mins**

---

## The Problem: Race Condition

When multiple threads access and modify shared data simultaneously, results become unpredictable.

```java
class Counter {
    int count = 0;

    void increment() {
        count++;  // PROBLEM: read → add 1 → write (3 steps, not atomic)
    }
}
```

If two threads both read `count = 5` at the same time, both compute `6`, and both write `6` — result should be `7` but is `6`. This is a **race condition**.

---

## 1. synchronized Keyword

`synchronized` ensures only one thread can execute a block at a time by acquiring a **monitor lock**.

### synchronized method

```java
class SafeCounter {
    int count = 0;

    synchronized void increment() {
        count++;  // only one thread at a time
    }

    synchronized int getCount() {
        return count;
    }
}
```

### synchronized block (more granular — preferred)

```java
class SafeCounter {
    int count = 0;
    Object lock = new Object();  // lock object

    void increment() {
        // Only lock the critical section, not the whole method
        synchronized (lock) {
            count++;
        }
        // other non-critical code can run concurrently
    }
}
```

### synchronized on `this`

```java
void increment() {
    synchronized (this) {  // uses the object itself as the lock
        count++;
    }
}
```

---

## 2. How the Lock Works

```
Thread-1 wants to run synchronized block
  → acquires lock on the object
  → executes the block
  → releases lock

Thread-2 arrives while Thread-1 holds lock
  → blocks (waits)
  → when Thread-1 releases, Thread-2 acquires
  → executes
```

**Only one thread holds the lock at a time.**

---

## 3. volatile Keyword

`volatile` ensures a variable's value is always read from/written to main memory, not a CPU cache. Solves **visibility** problems (not atomicity).

```java
class StatusFlag {
    volatile boolean running = true;  // volatile ensures all threads see the latest value

    void stop() {
        running = false;  // visible to all threads immediately
    }

    void run() {
        while (running) {  // reads latest value from main memory
            doWork();
        }
    }
}
```

**Without volatile:** Thread B might cache `running = true` and never see Thread A's `running = false`.

**volatile guarantees:**
- Visibility — all threads see latest value
- Ordering — prevents instruction reordering around the volatile variable

**volatile does NOT guarantee atomicity.** Use `synchronized` or `AtomicInteger` for compound operations like `count++`.

---

## 4. AtomicInteger & Atomic Classes

`java.util.concurrent.atomic` provides thread-safe primitives without explicit locking:

```java
import java.util.concurrent.atomic.AtomicInteger;

class AtomicCounter {
    AtomicInteger count = new AtomicInteger(0);

    void increment() {
        count.incrementAndGet();  // atomic — no synchronized needed
    }

    int getCount() {
        return count.get();
    }
}
```

### Common Atomic Operations

```java
AtomicInteger ai = new AtomicInteger(0);

ai.get();                        // read
ai.set(5);                       // write
ai.incrementAndGet();            // ++count, returns new value
ai.getAndIncrement();            // count++, returns old value
ai.addAndGet(10);                // count += 10
ai.compareAndSet(5, 10);         // if value == 5, set to 10, returns boolean
```

Other atomic classes: `AtomicLong`, `AtomicBoolean`, `AtomicReference<V>`

---

## 5. ReentrantLock (Explicit Lock)

More powerful than `synchronized` — supports timeout, interruptible lock, fairness.

```java
import java.util.concurrent.locks.ReentrantLock;

class LockCounter {
    int count = 0;
    ReentrantLock lock = new ReentrantLock();

    void increment() {
        lock.lock();
        try {
            count++;
        } finally {
            lock.unlock();  // ALWAYS unlock in finally!
        }
    }
}
```

### tryLock — avoid waiting indefinitely

```java
if (lock.tryLock(1, TimeUnit.SECONDS)) {
    try {
        // got the lock, do work
    } finally {
        lock.unlock();
    }
} else {
    System.out.println("Could not acquire lock, skipping");
}
```

---

## 6. Deadlock

Two threads each hold a lock the other needs, and both wait forever:

```java
Object lockA = new Object();
Object lockB = new Object();

Thread t1 = new Thread(() -> {
    synchronized (lockA) {
        Thread.sleep(100);
        synchronized (lockB) { }  // waiting for lockB
    }
});

Thread t2 = new Thread(() -> {
    synchronized (lockB) {
        Thread.sleep(100);
        synchronized (lockA) { }  // waiting for lockA
    }
});
// DEADLOCK — both wait forever!
```

**Prevention:** Always acquire locks in the same order.

---

## 7. Choosing the Right Tool

| Problem | Solution |
|---------|----------|
| Single variable increments | `AtomicInteger` |
| Visibility of simple flag | `volatile` |
| Complex block of code | `synchronized` block |
| Need timeout / interruptible | `ReentrantLock` |
| Multiple readers, one writer | `ReadWriteLock` |

---

## Today's Practice (10 mins)

```java
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class ThreadSafetyDemo {
    static int unsafeCount = 0;
    static AtomicInteger safeCount = new AtomicInteger(0);
    static int syncCount = 0;

    static synchronized void syncIncrement() {
        syncCount++;
    }

    public static void main(String[] args) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(10);

        for (int i = 0; i < 1000; i++) {
            executor.execute(() -> {
                unsafeCount++;              // NOT safe
                safeCount.incrementAndGet(); // safe
                syncIncrement();             // safe
            });
        }

        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        System.out.println("Expected: 1000");
        System.out.println("Unsafe:   " + unsafeCount);  // likely < 1000
        System.out.println("Atomic:   " + safeCount.get());  // 1000
        System.out.println("Sync:     " + syncCount);         // 1000
    }
}
```

---

## Spring Boot Connection
- Spring's `@Transactional` handles thread-safety at DB level via locks
- `synchronized` used in singleton Spring beans for shared state
- `AtomicInteger` used for request counters, rate limiting
- `volatile` used in flag-based circuit breakers
- Thread pool tuning: `spring.task.execution.pool.*` properties

---

## Key Takeaways
- Race condition = multiple threads modify shared state unsafely
- `synchronized` = one thread at a time; use on the smallest critical section
- `volatile` = visibility only; not for compound ops like `count++`
- `AtomicInteger` = lock-free thread safety for single variables
- `ReentrantLock` = more flexible than synchronized; always unlock in `finally`
- Deadlock = circular lock dependency; prevent by consistent lock ordering
