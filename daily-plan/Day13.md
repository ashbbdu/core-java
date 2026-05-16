# Day 13 — Multithreading: Thread & Runnable
**Phase 6 | Time: 30–45 mins**

---

## Why Multithreading?

A thread is the smallest unit of execution. Multithreading = multiple threads running concurrently.

```
Single-threaded:  Task1 → Task2 → Task3 (sequential, slow)
Multi-threaded:   Task1 ↘
                  Task2  → done faster
                  Task3 ↗
```

Spring Boot uses threads for:
- Handling multiple HTTP requests simultaneously (each request = its own thread)
- `@Async` background jobs
- Scheduled tasks (`@Scheduled`)
- Parallel data processing

---

## 1. Thread Lifecycle

```
NEW → RUNNABLE → (RUNNING) → BLOCKED/WAITING/TIMED_WAITING → TERMINATED
```

| State | Meaning |
|-------|---------|
| NEW | Thread created, not started |
| RUNNABLE | Ready to run (may or may not be executing) |
| BLOCKED | Waiting to acquire a lock |
| WAITING | Waiting indefinitely for another thread |
| TIMED_WAITING | Waiting for specified time (`sleep`, `join`) |
| TERMINATED | Finished execution |

---

## 2. Creating Threads — Way 1: Extend Thread

```java
class MyThread extends Thread {
    private String name;

    MyThread(String name) {
        this.name = name;
    }

    @Override
    public void run() {
        // this code runs in a separate thread
        for (int i = 1; i <= 5; i++) {
            System.out.println(name + " - count: " + i);
            try {
                Thread.sleep(100);  // pause 100ms
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}

public class ThreadDemo {
    public static void main(String[] args) {
        MyThread t1 = new MyThread("Thread-A");
        MyThread t2 = new MyThread("Thread-B");

        t1.start();  // starts the thread — calls run() in new thread
        t2.start();  // runs concurrently with t1

        // Output order is unpredictable — OS decides which thread runs when
    }
}
```

**NEVER call `run()` directly** — that just executes in the current thread, no new thread is created. Always call `start()`.

---

## 3. Creating Threads — Way 2: Implement Runnable (Preferred)

```java
class PrintTask implements Runnable {
    private String message;
    private int times;

    PrintTask(String message, int times) {
        this.message = message;
        this.times = times;
    }

    @Override
    public void run() {
        for (int i = 0; i < times; i++) {
            System.out.println(Thread.currentThread().getName() + ": " + message);
        }
    }
}

public class RunnableDemo {
    public static void main(String[] args) {
        Runnable task1 = new PrintTask("Hello", 3);
        Runnable task2 = new PrintTask("World", 3);

        Thread t1 = new Thread(task1, "Thread-1");
        Thread t2 = new Thread(task2, "Thread-2");

        t1.start();
        t2.start();
    }
}
```

### Lambda Shortcut (Runnable is a functional interface)

```java
Runnable task = () -> {
    for (int i = 0; i < 5; i++) {
        System.out.println(Thread.currentThread().getName() + ": " + i);
    }
};

new Thread(task, "MyThread").start();

// Inline
new Thread(() -> System.out.println("Quick task"), "QuickThread").start();
```

**Why Runnable over extending Thread?**
- Java doesn't allow multiple inheritance — extending Thread blocks you from extending anything else
- Runnable separates task from execution mechanism
- Works with ExecutorService (Day 15)

---

## 4. Thread Methods

```java
Thread t = new Thread(() -> {
    System.out.println("Running in: " + Thread.currentThread().getName());
});

t.setName("WorkerThread");
t.start();

// In the running thread:
Thread.currentThread().getName();  // get name of current thread
Thread.currentThread().getId();    // get thread ID

// Sleep — pause current thread for ms milliseconds
try {
    Thread.sleep(1000);  // sleep 1 second
} catch (InterruptedException e) {
    Thread.currentThread().interrupt();  // restore interrupted status
}

// join — wait for thread to finish
t.join();                  // wait until t finishes
t.join(2000);              // wait max 2 seconds

// Daemon thread — runs in background, killed when main thread exits
t.setDaemon(true);         // must be set before start()
t.start();
```

---

## 5. Thread Priority

```java
Thread t1 = new Thread(task1);
Thread t2 = new Thread(task2);

t1.setPriority(Thread.MIN_PRIORITY);   // 1
t2.setPriority(Thread.MAX_PRIORITY);   // 10
// Default is Thread.NORM_PRIORITY = 5

t1.start();
t2.start();
// Priority is a hint to scheduler — not a guarantee
```

---

## 6. Thread Safety Problem (Preview)

```java
class Counter {
    int count = 0;

    void increment() {
        count++;  // NOT thread-safe! Read-modify-write is three steps
    }
}

Counter counter = new Counter();

// Two threads both incrementing
Thread t1 = new Thread(() -> {
    for (int i = 0; i < 1000; i++) counter.increment();
});
Thread t2 = new Thread(() -> {
    for (int i = 0; i < 1000; i++) counter.increment();
});

t1.start(); t2.start();
t1.join();  t2.join();

System.out.println(counter.count);  // expected 2000, but could be less!
```

The `count++` operation is not atomic — this is a **race condition**. We'll fix this with `synchronized` (Day 16) and `AtomicInteger` (Day 17).

---

## Today's Practice (10 mins)

Write a program that starts 3 threads, each printing its name and a number 1–5 with 100ms delay:

```java
public class ThreadPractice {
    public static void main(String[] args) throws InterruptedException {
        Runnable countTask = () -> {
            String name = Thread.currentThread().getName();
            for (int i = 1; i <= 5; i++) {
                System.out.println(name + " → " + i);
                try { Thread.sleep(100); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        };

        Thread t1 = new Thread(countTask, "Thread-A");
        Thread t2 = new Thread(countTask, "Thread-B");
        Thread t3 = new Thread(countTask, "Thread-C");

        t1.start();
        t2.start();
        t3.start();

        // Wait for all to complete
        t1.join();
        t2.join();
        t3.join();

        System.out.println("All threads done");
    }
}
```

---

## Spring Boot Connection
- Tomcat (embedded) creates a thread pool for each HTTP request
- `@Async` methods run in separate threads managed by Spring's executor
- `CompletableFuture` (Day 18) is how Spring returns async results
- Understanding threads helps debug issues like request timeouts and blocking calls

---

## Key Takeaways
- Thread: `new Thread(runnable).start()` — always `start()`, never `run()`
- Runnable: preferred over extending Thread (functional interface, works with lambdas)
- `Thread.sleep()` pauses; `join()` waits for another thread to finish
- Multiple threads accessing shared state = race condition (unsynchronized)
- Thread scheduling is non-deterministic — output order varies
