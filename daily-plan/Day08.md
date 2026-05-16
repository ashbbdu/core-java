# Day 8 — Stream API: sorted(), distinct(), limit(), skip()
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## 1. sorted()

Sorts stream elements. Uses natural ordering by default, or a custom `Comparator`.

```java
List<Integer> numbers = Arrays.asList(5, 2, 8, 1, 9, 3);

// Natural order (ascending)
List<Integer> sorted = numbers.stream()
    .sorted()
    .collect(Collectors.toList());
System.out.println(sorted);  // [1, 2, 3, 5, 8, 9]

// Descending
List<Integer> desc = numbers.stream()
    .sorted(Comparator.reverseOrder())
    .collect(Collectors.toList());
System.out.println(desc);    // [9, 8, 5, 3, 2, 1]
```

### Sorting Objects

```java
List<Employee> employees = Arrays.asList(
    new Employee("Charlie", "Engineering", 90000),
    new Employee("Alice", "Marketing", 75000),
    new Employee("Bob", "Engineering", 60000),
    new Employee("Diana", "HR", 80000)
);

// Sort by salary ascending
List<Employee> bySalary = employees.stream()
    .sorted(Comparator.comparingDouble(Employee::getSalary))
    .collect(Collectors.toList());

// Sort by salary descending
List<Employee> bySalaryDesc = employees.stream()
    .sorted(Comparator.comparingDouble(Employee::getSalary).reversed())
    .collect(Collectors.toList());

// Sort by name alphabetically
List<Employee> byName = employees.stream()
    .sorted(Comparator.comparing(Employee::getName))
    .collect(Collectors.toList());

// Multi-level sort: by department, then by salary
List<Employee> multiSort = employees.stream()
    .sorted(Comparator.comparing(Employee::getDepartment)
                      .thenComparingDouble(Employee::getSalary))
    .collect(Collectors.toList());
```

---

## 2. distinct()

Removes duplicate elements. Uses `equals()` and `hashCode()`.

```java
List<Integer> withDuplicates = Arrays.asList(1, 2, 2, 3, 3, 3, 4, 4, 5);

List<Integer> unique = withDuplicates.stream()
    .distinct()
    .collect(Collectors.toList());
System.out.println(unique);  // [1, 2, 3, 4, 5]

// With strings
List<String> names = Arrays.asList("Alice", "Bob", "Alice", "Charlie", "Bob");
List<String> uniqueNames = names.stream()
    .distinct()
    .collect(Collectors.toList());
System.out.println(uniqueNames);  // [Alice, Bob, Charlie]
```

**For custom objects**, `distinct()` relies on `equals()` and `hashCode()` being properly implemented in your class.

---

## 3. limit() and skip()

### limit(n) — take only the first n elements

```java
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

List<Integer> firstFive = numbers.stream()
    .limit(5)
    .collect(Collectors.toList());
System.out.println(firstFive);  // [1, 2, 3, 4, 5]

// Common: top 3 highest salaries
List<Employee> top3 = employees.stream()
    .sorted(Comparator.comparingDouble(Employee::getSalary).reversed())
    .limit(3)
    .collect(Collectors.toList());
```

### skip(n) — skip the first n elements

```java
List<Integer> fromSixOnward = numbers.stream()
    .skip(5)
    .collect(Collectors.toList());
System.out.println(fromSixOnward);  // [6, 7, 8, 9, 10]
```

### Pagination with skip + limit

```java
int pageNumber = 2;  // 0-indexed
int pageSize = 3;

List<Employee> page = employees.stream()
    .sorted(Comparator.comparing(Employee::getName))
    .skip((long) pageNumber * pageSize)   // skip pages before current
    .limit(pageSize)                       // take only page size
    .collect(Collectors.toList());
```

---

## 4. peek()

Lets you inspect elements without changing them. Useful for debugging.

```java
List<Integer> result = numbers.stream()
    .filter(n -> n > 3)
    .peek(n -> System.out.println("After filter: " + n))
    .map(n -> n * 2)
    .peek(n -> System.out.println("After map: " + n))
    .collect(Collectors.toList());
```

**Use only for debugging** — don't use `peek` for real side effects in production.

---

## 5. Combining Operations

```java
List<Employee> employees = getEmployees();

// Real-world query:
// "Find top 5 Engineering employees by salary, return their names"
List<String> top5Names = employees.stream()
    .filter(e -> "Engineering".equals(e.getDepartment()))
    .sorted(Comparator.comparingDouble(Employee::getSalary).reversed())
    .limit(5)
    .map(Employee::getName)
    .collect(Collectors.toList());
```

```java
// "Get unique departments, sorted alphabetically"
List<String> departments = employees.stream()
    .map(Employee::getDepartment)
    .distinct()
    .sorted()
    .collect(Collectors.toList());
```

---

## Today's Practice (10 mins)

Use this data:
```java
List<Integer> numbers = Arrays.asList(5, 3, 8, 1, 9, 2, 7, 4, 6, 3, 8, 1);
```

1. Get unique numbers, sorted ascending
2. Get top 3 unique numbers (highest)
3. Skip the 2 lowest, take the next 3

```java
// 1. Unique sorted
List<Integer> unique = numbers.stream()
    .distinct()
    .sorted()
    .collect(Collectors.toList());
System.out.println(unique);  // [1, 2, 3, 4, 5, 6, 7, 8, 9]

// 2. Top 3 unique
List<Integer> top3 = numbers.stream()
    .distinct()
    .sorted(Comparator.reverseOrder())
    .limit(3)
    .collect(Collectors.toList());
System.out.println(top3);  // [9, 8, 7]

// 3. Skip 2 lowest, take next 3
List<Integer> middle = numbers.stream()
    .distinct()
    .sorted()
    .skip(2)
    .limit(3)
    .collect(Collectors.toList());
System.out.println(middle);  // [3, 4, 5]
```

---

## Spring Boot Connection
- `sorted()` replaces `ORDER BY` for in-memory sorting after fetch
- `distinct()` deduplicates results when queries return duplicates
- `limit()`/`skip()` used for manual pagination when Spring Pageable isn't available
- `peek()` used to add logging to stream pipelines during debugging

---

## Key Takeaways
- `sorted()` — natural order or custom `Comparator`; use `Comparator.comparing()` for objects
- `distinct()` — removes duplicates based on `equals()` and `hashCode()`
- `limit(n)` — first n elements; `skip(n)` — skip first n
- `skip + limit = pagination`
- `peek()` — debug only, don't use for real logic
