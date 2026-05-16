# Day 35 — Collections Framework Deep Dive
**Supporting Topic | Time: 30–45 mins**

---

## Why Collections Today?

Spring Boot services constantly return `List<T>`, `Map<K,V>`, `Set<T>`. You need to choose the right collection and understand performance implications.

---

## 1. Collection Hierarchy Overview

```
Iterable
└── Collection
    ├── List
    │   ├── ArrayList        — dynamic array, fast random access
    │   ├── LinkedList       — doubly linked, fast insert/delete at ends
    │   └── Vector (legacy)
    ├── Set
    │   ├── HashSet          — no order, O(1) lookup
    │   ├── LinkedHashSet    — insertion order, O(1) lookup
    │   └── TreeSet          — sorted, O(log n) lookup
    └── Queue
        ├── PriorityQueue    — natural/custom order
        └── ArrayDeque       — double-ended queue, stack operations

Map (not Collection, but part of framework)
├── HashMap         — no order, O(1)
├── LinkedHashMap   — insertion or access order
├── TreeMap         — sorted by key
└── EnumMap         — optimized for enum keys
```

---

## 2. List — When to Use What

### ArrayList (95% of cases)

```java
List<String> list = new ArrayList<>();  // default capacity 10, grows by 50%
List<String> sized = new ArrayList<>(100);  // pre-sized if you know approximate size

list.add("Alice");
list.add(0, "Bob");      // insert at index — O(n) shift
list.get(2);              // O(1) — fast random access
list.remove(0);          // O(n) — shifts elements
list.indexOf("Alice");   // O(n)

// Iteration — for-each is most common
for (String s : list) { }
list.forEach(System.out::println);
```

### LinkedList (for frequent head/tail operations)

```java
LinkedList<String> ll = new LinkedList<>();
ll.addFirst("Bob");      // O(1)
ll.addLast("Alice");     // O(1)
ll.removeFirst();        // O(1)
ll.removeLast();         // O(1)
ll.get(2);               // O(n) — bad for random access

// Use as Queue
Queue<String> queue = new LinkedList<>();
queue.offer("task1");    // add to tail
queue.poll();            // remove from head

// Use as Stack (or better: ArrayDeque)
Deque<String> stack = new LinkedList<>();
stack.push("item");
stack.pop();
```

---

## 3. Set — Uniqueness Guarantee

```java
// HashSet — fastest, no order
Set<String> set = new HashSet<>();
set.add("Apple");
set.add("Apple");   // ignored — duplicate
set.add("Banana");
System.out.println(set.size());  // 2

// LinkedHashSet — maintains insertion order
Set<String> ordered = new LinkedHashSet<>();
ordered.add("Banana");
ordered.add("Apple");
ordered.add("Cherry");
System.out.println(ordered);  // [Banana, Apple, Cherry] — insertion order

// TreeSet — always sorted
Set<String> sorted = new TreeSet<>();
sorted.add("Banana");
sorted.add("Apple");
sorted.add("Cherry");
System.out.println(sorted);  // [Apple, Banana, Cherry] — alphabetical
```

### Custom Object in Set — equals() and hashCode()

```java
class User {
    Long id;
    String email;

    // MUST override both for Set/HashMap to work correctly
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        return Objects.equals(id, ((User)o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

Set<User> users = new HashSet<>();
User u1 = new User(1L, "alice@test.com");
User u2 = new User(1L, "alice@test.com");
users.add(u1);
users.add(u2);
System.out.println(users.size());  // 1 — treated as same (equal)
```

---

## 4. Map — Key-Value Storage

```java
Map<String, Integer> scores = new HashMap<>();

// Put
scores.put("Alice", 95);
scores.put("Bob", 87);
scores.put("Alice", 100);  // overwrites — map has one entry per key

// Get
Integer alice = scores.get("Alice");         // 100
Integer carol = scores.get("Carol");         // null
Integer safe  = scores.getOrDefault("Carol", 0);  // 0 — no NPE

// Check
scores.containsKey("Bob");    // true
scores.containsValue(95);     // false (was overwritten to 100)
scores.size();                // 2

// Iterate
scores.forEach((name, score) -> System.out.println(name + ": " + score));

for (Map.Entry<String, Integer> entry : scores.entrySet()) {
    System.out.println(entry.getKey() + " = " + entry.getValue());
}

// Compute operations (Java 8+)
scores.computeIfAbsent("Diana", k -> 0);   // add with default only if key missing
scores.computeIfPresent("Bob", (k, v) -> v + 10);  // update only if key exists
scores.merge("Alice", 5, Integer::sum);    // add 5 to existing, or set 5 if absent
```

---

## 5. Queue and Deque

```java
// Queue — FIFO
Queue<String> queue = new ArrayDeque<>();
queue.offer("first");
queue.offer("second");
queue.offer("third");

System.out.println(queue.peek());   // "first" — view without removing
System.out.println(queue.poll());   // "first" — remove and return
System.out.println(queue.size());   // 2

// Deque as Stack — LIFO
Deque<String> stack = new ArrayDeque<>();
stack.push("first");   // addFirst
stack.push("second");
stack.push("third");

System.out.println(stack.pop());   // "third" — LIFO
System.out.println(stack.peek());  // "second"

// PriorityQueue — ordered by priority
PriorityQueue<Integer> pq = new PriorityQueue<>();  // min-heap
pq.offer(5); pq.offer(1); pq.offer(3);
System.out.println(pq.poll());  // 1 — lowest first

// Max-heap
PriorityQueue<Integer> maxPq = new PriorityQueue<>(Comparator.reverseOrder());
maxPq.offer(5); maxPq.offer(1); maxPq.offer(3);
System.out.println(maxPq.poll());  // 5 — highest first
```

---

## 6. Utility Methods

```java
import java.util.Collections;

List<Integer> list = new ArrayList<>(Arrays.asList(5, 2, 8, 1, 9, 3));

Collections.sort(list);                            // [1, 2, 3, 5, 8, 9]
Collections.sort(list, Comparator.reverseOrder()); // [9, 8, 5, 3, 2, 1]
Collections.shuffle(list);                         // random order
Collections.reverse(list);                         // reverse in place
Collections.max(list);                             // max element
Collections.min(list);                             // min element
Collections.frequency(list, 5);                    // count occurrences
Collections.nCopies(3, "X");                       // ["X", "X", "X"]

// Immutable collections (Java 9+) — can't add/remove
List<String>         immutableList = List.of("a", "b", "c");
Set<String>          immutableSet  = Set.of("x", "y");
Map<String, Integer> immutableMap  = Map.of("a", 1, "b", 2);
```

---

## 7. Choosing the Right Collection

| Need | Use |
|------|-----|
| Ordered, allow duplicates | `ArrayList` |
| Frequent head/tail insert/remove | `LinkedList` / `ArrayDeque` |
| Unique items, fast lookup | `HashSet` |
| Unique items, preserve insertion order | `LinkedHashSet` |
| Unique items, sorted | `TreeSet` |
| Key-value, fast lookup | `HashMap` |
| Key-value, insertion order | `LinkedHashMap` |
| Key-value, sorted keys | `TreeMap` |
| FIFO queue | `ArrayDeque` |
| Priority-based processing | `PriorityQueue` |
| Thread-safe key-value | `ConcurrentHashMap` |

---

## Today's Practice (10 mins)

```java
// Task: Process a list of transactions and produce a report
record Transaction(String type, double amount, String userId) {}

List<Transaction> txns = Arrays.asList(
    new Transaction("CREDIT", 500.0, "U1"),
    new Transaction("DEBIT",  200.0, "U1"),
    new Transaction("CREDIT", 300.0, "U2"),
    new Transaction("DEBIT",  100.0, "U2"),
    new Transaction("CREDIT", 1000.0, "U1")
);

// 1. Total credits vs debits
Map<String, Double> totals = txns.stream()
    .collect(Collectors.groupingBy(Transaction::type, Collectors.summingDouble(Transaction::amount)));

// 2. Balance per user
Map<String, Double> balances = txns.stream()
    .collect(Collectors.groupingBy(Transaction::userId,
        Collectors.summingDouble(t -> "CREDIT".equals(t.type()) ? t.amount() : -t.amount())));

// 3. Top user by net balance
balances.entrySet().stream()
    .max(Map.Entry.comparingByValue())
    .ifPresent(e -> System.out.println("Top user: " + e.getKey() + " = " + e.getValue()));
```

---

## Key Takeaways
- `ArrayList` for general lists; `LinkedList` only for frequent head/tail operations
- `HashSet` for fast unique lookup; `LinkedHashSet` for insertion order; `TreeSet` for sorted
- `HashMap` for fast K-V; `LinkedHashMap` preserves order; `TreeMap` sorts by key
- Override `equals()` AND `hashCode()` when using custom objects in Sets/Maps
- `Collections.unmodifiableList()` and `List.of()` for immutable collections
