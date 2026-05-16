# Day 9 — Stream API: reduce() & collect()
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## 1. reduce()

Combines all elements into a single result by repeatedly applying a binary operation.

```
[1, 2, 3, 4, 5] → reduce with (+) → ((((1+2)+3)+4)+5) = 15
```

### Basic reduce

```java
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5);

// With identity (starting value)
int sum = numbers.stream()
    .reduce(0, (a, b) -> a + b);
System.out.println(sum);  // 15

// With method reference
int sum2 = numbers.stream()
    .reduce(0, Integer::sum);
System.out.println(sum2);  // 15

// Product
int product = numbers.stream()
    .reduce(1, (a, b) -> a * b);
System.out.println(product);  // 120

// Max
int max = numbers.stream()
    .reduce(Integer.MIN_VALUE, Integer::max);
System.out.println(max);  // 5
```

### Without identity — returns Optional

```java
// When list might be empty, reduce without identity returns Optional
Optional<Integer> sum = numbers.stream()
    .reduce((a, b) -> a + b);

sum.ifPresent(System.out::println);  // 15

// Empty list case
Optional<Integer> emptySum = Stream.<Integer>empty()
    .reduce((a, b) -> a + b);
System.out.println(emptySum.isPresent());  // false
```

### Reduce on Objects

```java
List<Employee> employees = getEmployees();

// Total salary
double totalSalary = employees.stream()
    .map(Employee::getSalary)
    .reduce(0.0, Double::sum);

// Concatenate names
String allNames = employees.stream()
    .map(Employee::getName)
    .reduce("", (a, b) -> a + (a.isEmpty() ? "" : ", ") + b);
System.out.println(allNames);  // Alice, Bob, Charlie
```

**Note:** For sums/averages on numeric streams, prefer `IntStream.sum()`, `mapToDouble().sum()` etc. — more readable and efficient than `reduce()`.

---

## 2. collect()

The most important terminal operation. Gathers stream elements into a container.

`collect(Collector)` takes a `Collector` which describes how to assemble the result.

### Collectors.toList()

```java
List<String> result = names.stream()
    .filter(s -> s.length() > 3)
    .collect(Collectors.toList());
```

### Collectors.toSet()

```java
Set<String> uniqueDepts = employees.stream()
    .map(Employee::getDepartment)
    .collect(Collectors.toSet());
```

### Collectors.toMap()

```java
// key → value mapping
Map<String, Double> nameSalaryMap = employees.stream()
    .collect(Collectors.toMap(
        Employee::getName,    // key extractor
        Employee::getSalary   // value extractor
    ));

System.out.println(nameSalaryMap.get("Alice"));  // 75000.0

// If duplicate keys possible, add merge function
Map<String, Double> safeMap = employees.stream()
    .collect(Collectors.toMap(
        Employee::getName,
        Employee::getSalary,
        (existing, newVal) -> existing  // keep first on duplicate
    ));
```

### Collectors.joining()

```java
List<String> names = Arrays.asList("Alice", "Bob", "Charlie");

String joined = names.stream()
    .collect(Collectors.joining());
System.out.println(joined);  // AliceBobCharlie

String withComma = names.stream()
    .collect(Collectors.joining(", "));
System.out.println(withComma);  // Alice, Bob, Charlie

String withAll = names.stream()
    .collect(Collectors.joining(", ", "[", "]"));
System.out.println(withAll);  // [Alice, Bob, Charlie]
```

### Collectors.counting()

```java
long count = employees.stream()
    .filter(e -> "Engineering".equals(e.getDepartment()))
    .collect(Collectors.counting());
// same as .count()
```

### Collectors.summarizingDouble()

```java
DoubleSummaryStatistics stats = employees.stream()
    .collect(Collectors.summarizingDouble(Employee::getSalary));

System.out.println("Count: "   + stats.getCount());
System.out.println("Sum: "     + stats.getSum());
System.out.println("Min: "     + stats.getMin());
System.out.println("Max: "     + stats.getMax());
System.out.println("Average: " + stats.getAverage());
```

---

## 3. Collectors.groupingBy()

Groups elements by a key. Returns `Map<K, List<V>>`.

```java
// Group employees by department
Map<String, List<Employee>> byDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));

byDept.forEach((dept, emps) ->
    System.out.println(dept + ": " + emps.stream()
        .map(Employee::getName)
        .collect(Collectors.joining(", ")))
);
// Engineering: Alice, Charlie
// Marketing: Bob
// HR: Diana
```

### groupingBy with downstream collector

```java
// Count employees per department
Map<String, Long> countByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.counting()
    ));
System.out.println(countByDept);  // {Engineering=2, Marketing=1, HR=1}

// Average salary per department
Map<String, Double> avgSalaryByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.averagingDouble(Employee::getSalary)
    ));

// List of names per department
Map<String, List<String>> namesByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.mapping(Employee::getName, Collectors.toList())
    ));
```

---

## Today's Practice (10 mins)

```java
List<Employee> employees = Arrays.asList(
    new Employee("Alice",   "Engineering", 90000),
    new Employee("Bob",     "Marketing",   50000),
    new Employee("Charlie", "Engineering", 80000),
    new Employee("Diana",   "HR",          60000),
    new Employee("Eve",     "Marketing",   55000),
    new Employee("Frank",   "Engineering", 95000)
);

// 1. Total salary of all employees
double total = employees.stream()
    .mapToDouble(Employee::getSalary)
    .sum();

// 2. Names of all employees joined with ", "
String allNames = employees.stream()
    .map(Employee::getName)
    .collect(Collectors.joining(", "));

// 3. Count per department
Map<String, Long> countMap = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));

// 4. Average salary per department
Map<String, Double> avgMap = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.averagingDouble(Employee::getSalary)));
```

---

## Spring Boot Connection
- `collect(Collectors.toList())` = what every service method returns after stream processing
- `groupingBy()` replaces `GROUP BY` SQL when processing in Java
- `joining()` used for building query strings, CSV exports, log messages
- `toMap()` used to build lookup maps from DB results for O(1) access

---

## Key Takeaways
- `reduce()` collapses stream to single value; use identity version for safety
- `collect()` is the most-used terminal op — assembles results
- `Collectors.toList()`, `toSet()`, `toMap()`, `joining()` are daily tools
- `groupingBy()` is the most powerful collector — produces grouped maps
- Downstream collectors in `groupingBy` let you count, average, map within groups
