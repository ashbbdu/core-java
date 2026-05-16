# Day 11 — Stream Practice: flatMap, findFirst, anyMatch & Mixed Challenges
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## 1. flatMap()

`map()` transforms each element to one result.
`flatMap()` transforms each element to a **stream of results** and flattens them into one stream.

```
map:     [[1,2], [3,4], [5,6]]  →  [[1,2], [3,4], [5,6]]  (still nested)
flatMap: [[1,2], [3,4], [5,6]]  →  [1, 2, 3, 4, 5, 6]    (flattened)
```

```java
// Without flatMap — wrong, returns Stream<Stream<String>>
List<List<String>> nested = Arrays.asList(
    Arrays.asList("Alice", "Bob"),
    Arrays.asList("Charlie", "Diana"),
    Arrays.asList("Eve")
);

// With flatMap — correct, returns Stream<String>
List<String> flat = nested.stream()
    .flatMap(Collection::stream)
    .collect(Collectors.toList());
System.out.println(flat);  // [Alice, Bob, Charlie, Diana, Eve]
```

### Real-world flatMap

```java
// Each employee has a list of skills
class Employee {
    String name;
    List<String> skills;
    // ...
}

List<Employee> employees = Arrays.asList(
    new Employee("Alice", Arrays.asList("Java", "Spring", "SQL")),
    new Employee("Bob",   Arrays.asList("Python", "Java")),
    new Employee("Charlie", Arrays.asList("SQL", "MongoDB"))
);

// All unique skills across all employees
List<String> allSkills = employees.stream()
    .flatMap(e -> e.getSkills().stream())
    .distinct()
    .sorted()
    .collect(Collectors.toList());
System.out.println(allSkills);  // [Java, MongoDB, Python, SQL, Spring]
```

```java
// Employees who know "Java"
List<String> javaDevs = employees.stream()
    .filter(e -> e.getSkills().contains("Java"))
    .map(Employee::getName)
    .collect(Collectors.toList());
System.out.println(javaDevs);  // [Alice, Bob]
```

---

## 2. Finding Elements

### findFirst() — returns first element matching filter
```java
List<Employee> employees = getEmployees();

Optional<Employee> first = employees.stream()
    .filter(e -> "Engineering".equals(e.getDepartment()))
    .findFirst();

first.ifPresent(e -> System.out.println("First engineer: " + e.getName()));
```

### findAny() — returns any element (better for parallel streams)
```java
Optional<Employee> any = employees.parallelStream()
    .filter(e -> e.getSalary() > 80000)
    .findAny();
```

---

## 3. Matching Operations

All return `boolean`.

```java
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

// anyMatch — at least one matches
boolean hasEven = numbers.stream().anyMatch(n -> n % 2 == 0);
System.out.println(hasEven);  // true

// allMatch — all must match
boolean allPositive = numbers.stream().allMatch(n -> n > 0);
System.out.println(allPositive);  // true

// noneMatch — none must match
boolean noNegatives = numbers.stream().noneMatch(n -> n < 0);
System.out.println(noNegatives);  // true
```

```java
// Practical use
List<Employee> employees = getEmployees();

boolean anyHighEarner  = employees.stream().anyMatch(e -> e.getSalary() > 100000);
boolean allExperienced = employees.stream().allMatch(e -> e.getAge() >= 25);
boolean noNegSalary    = employees.stream().noneMatch(e -> e.getSalary() < 0);
```

---

## 4. min() and max()

```java
Optional<Employee> highestPaid = employees.stream()
    .max(Comparator.comparingDouble(Employee::getSalary));

Optional<Employee> youngest = employees.stream()
    .min(Comparator.comparingInt(Employee::getAge));

highestPaid.ifPresent(e -> System.out.println("Highest: " + e.getName()));
youngest.ifPresent(e -> System.out.println("Youngest: " + e.getName()));
```

---

## 5. count()

```java
long engineeringCount = employees.stream()
    .filter(e -> "Engineering".equals(e.getDepartment()))
    .count();
System.out.println(engineeringCount);  // 3
```

---

## 6. Intermediate vs Terminal Operations Reference

| Intermediate (returns Stream) | Terminal (returns result) |
|------------------------------|--------------------------|
| `filter()` | `collect()` |
| `map()` | `forEach()` |
| `flatMap()` | `count()` |
| `sorted()` | `reduce()` |
| `distinct()` | `findFirst()` / `findAny()` |
| `limit()` / `skip()` | `anyMatch()` / `allMatch()` / `noneMatch()` |
| `peek()` | `min()` / `max()` |

---

## Today's Challenge Problems (15 mins)

### Setup:
```java
List<String> sentences = Arrays.asList(
    "the quick brown fox",
    "jumps over the lazy dog",
    "the fox is quick"
);
```

**Problem 1:** Get all unique words across all sentences, sorted.
```java
List<String> uniqueWords = sentences.stream()
    .flatMap(s -> Arrays.stream(s.split(" ")))
    .distinct()
    .sorted()
    .collect(Collectors.toList());
System.out.println(uniqueWords);
```

**Problem 2:** Count total number of words.
```java
long totalWords = sentences.stream()
    .flatMap(s -> Arrays.stream(s.split(" ")))
    .count();
```

**Problem 3:** Frequency of each word.
```java
Map<String, Long> wordFreq = sentences.stream()
    .flatMap(s -> Arrays.stream(s.split(" ")))
    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
wordFreq.forEach((w, c) -> System.out.println(w + ": " + c));
```

**Problem 4:** Does any sentence contain "fox"?
```java
boolean hasFox = sentences.stream().anyMatch(s -> s.contains("fox"));
System.out.println(hasFox);  // true
```

---

## Key Takeaways
- `flatMap()` — one element → many elements, flattened; use when elements are collections
- `findFirst()` → Optional; good with filter for safe lookup
- `anyMatch / allMatch / noneMatch` — boolean checks on the entire stream
- `min / max` → Optional; use `Comparator.comparing...` on objects
- `count()` = terminal operation that returns a long
