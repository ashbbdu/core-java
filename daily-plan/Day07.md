# Day 7 — Stream API: Introduction, filter() & map()
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## What is the Stream API?

A Stream is a sequence of elements that you can process with operations in a **pipeline**.

```
Source → Intermediate Operations → Terminal Operation
```

Key properties:
- **Lazy** — intermediate operations don't execute until a terminal operation is called
- **Single-use** — once consumed, a stream cannot be reused
- **Does not modify the source** — your original list is unchanged
- **Can be parallelized** easily

```java
List<String> names = Arrays.asList("Alice", "Bob", "Charlie", "Anna", "David");

// Pipeline: source → filter → map → collect
List<String> result = names.stream()           // 1. create stream from list
    .filter(name -> name.startsWith("A"))      // 2. intermediate: keep only names starting with A
    .map(String::toUpperCase)                  // 3. intermediate: transform to uppercase
    .collect(Collectors.toList());             // 4. terminal: gather results into a list

System.out.println(result);  // [ALICE, ANNA]
```

---

## 1. Creating Streams

```java
// From Collection
List<Integer> list = Arrays.asList(1, 2, 3, 4, 5);
Stream<Integer> s1 = list.stream();

// From Array
int[] arr = {1, 2, 3};
IntStream s2 = Arrays.stream(arr);

// From values directly
Stream<String> s3 = Stream.of("a", "b", "c");

// From range (IntStream)
IntStream s4 = IntStream.range(1, 6);        // 1, 2, 3, 4, 5
IntStream s5 = IntStream.rangeClosed(1, 5);  // 1, 2, 3, 4, 5

// Infinite stream (use with limit)
Stream<Integer> s6 = Stream.iterate(0, n -> n + 2).limit(5);  // 0, 2, 4, 6, 8
```

---

## 2. filter()

Keeps only elements that match a `Predicate`. Removes the rest.

```java
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

// Keep only even numbers
List<Integer> evens = numbers.stream()
    .filter(n -> n % 2 == 0)
    .collect(Collectors.toList());
System.out.println(evens);  // [2, 4, 6, 8, 10]

// Multiple filters
List<Integer> result = numbers.stream()
    .filter(n -> n > 3)
    .filter(n -> n < 8)
    .collect(Collectors.toList());
System.out.println(result);  // [4, 5, 6, 7]
```

```java
// Filter objects
class Employee {
    String name;
    String department;
    double salary;
    // constructor, getters...
}

List<Employee> employees = getEmployees();

// Employees in Engineering with salary > 50000
List<Employee> result = employees.stream()
    .filter(e -> e.getDepartment().equals("Engineering"))
    .filter(e -> e.getSalary() > 50000)
    .collect(Collectors.toList());
```

---

## 3. map()

Transforms each element. Takes a `Function<T, R>`. The result type can differ from the input.

```java
List<String> names = Arrays.asList("alice", "bob", "charlie");

// String → String (uppercase)
List<String> upper = names.stream()
    .map(String::toUpperCase)
    .collect(Collectors.toList());
System.out.println(upper);  // [ALICE, BOB, CHARLIE]

// String → Integer (length)
List<Integer> lengths = names.stream()
    .map(String::length)
    .collect(Collectors.toList());
System.out.println(lengths);  // [5, 3, 7]

// Object → field value (entity to DTO pattern)
List<Employee> employees = getEmployees();

List<String> names = employees.stream()
    .map(Employee::getName)      // Employee → String
    .collect(Collectors.toList());

List<EmployeeDTO> dtos = employees.stream()
    .map(e -> new EmployeeDTO(e.getName(), e.getDepartment()))  // Employee → DTO
    .collect(Collectors.toList());
```

---

## 4. Primitive Streams (Performance)

When working with `int`, `long`, `double`, use specialized streams to avoid boxing overhead:

```java
// IntStream — avoids Integer autoboxing
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5);

int sum = numbers.stream()
    .mapToInt(Integer::intValue)   // Stream<Integer> → IntStream
    .sum();
System.out.println(sum);  // 15

// Direct IntStream
int sum2 = IntStream.rangeClosed(1, 5).sum();  // 15
double avg = IntStream.rangeClosed(1, 5).average().getAsDouble();  // 3.0
```

```java
// mapToInt, mapToLong, mapToDouble — convert to primitive streams
List<Employee> employees = getEmployees();

double avgSalary = employees.stream()
    .mapToDouble(Employee::getSalary)
    .average()
    .orElse(0.0);
```

---

## 5. filter + map Combined

This is the most common Stream pattern you'll write:

```java
List<Employee> employees = Arrays.asList(
    new Employee("Alice", "Engineering", 75000),
    new Employee("Bob", "Marketing", 45000),
    new Employee("Charlie", "Engineering", 90000),
    new Employee("Diana", "HR", 55000),
    new Employee("Eve", "Engineering", 60000)
);

// Names of Engineering employees earning > 70000
List<String> highEarners = employees.stream()
    .filter(e -> "Engineering".equals(e.getDepartment()))
    .filter(e -> e.getSalary() > 70000)
    .map(Employee::getName)
    .collect(Collectors.toList());

System.out.println(highEarners);  // [Alice, Charlie]
```

---

## Today's Practice (10 mins)

Given this list:
```java
List<String> words = Arrays.asList(
    "apple", "banana", "apricot", "cherry", "avocado", "blueberry", "almond"
);
```

1. Filter words starting with "a"
2. Map them to uppercase
3. Collect to list and print

```java
List<String> result = words.stream()
    .filter(w -> w.startsWith("a"))
    .map(String::toUpperCase)
    .collect(Collectors.toList());
System.out.println(result);  // [APPLE, APRICOT, AVOCADO, ALMOND]
```

Also:
```java
// Count words longer than 5 characters
long count = words.stream()
    .filter(w -> w.length() > 5)
    .count();
System.out.println(count);  // 4
```

---

## Spring Boot Connection
- `findAll()` returns `List<Entity>` → `.stream().filter().map()` to process
- Entity to DTO conversion: `employees.stream().map(EmployeeMapper::toDto).collect(...)`
- Service layer filtering: filter by status, department, date range
- `@Query` + stream processing = powerful data retrieval

---

## Key Takeaways
- Stream pipeline: source → intermediate ops → terminal op
- `filter(predicate)` — keep matching elements
- `map(function)` — transform each element
- Operations are lazy — nothing runs until terminal
- Original collection is never modified
- Use `IntStream`/`DoubleStream` for numeric operations to avoid boxing
