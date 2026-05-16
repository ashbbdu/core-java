# Day 10 — Stream Practice: groupingBy, counting, frequency maps
**Phase 5 — Java 8+ | Time: 30–45 mins**

---

## Setup — Employee Data

Use this throughout today's practice:

```java
import java.util.*;
import java.util.stream.*;
import java.util.function.*;

class Employee {
    private String name;
    private String department;
    private double salary;
    private int age;

    public Employee(String name, String department, double salary, int age) {
        this.name = name;
        this.department = department;
        this.salary = salary;
        this.age = age;
    }

    public String getName()       { return name; }
    public String getDepartment() { return department; }
    public double getSalary()     { return salary; }
    public int getAge()           { return age; }

    @Override
    public String toString() {
        return name + "(" + department + ", " + salary + ")";
    }
}

List<Employee> employees = Arrays.asList(
    new Employee("Alice",   "Engineering", 90000, 32),
    new Employee("Bob",     "Marketing",   50000, 28),
    new Employee("Charlie", "Engineering", 80000, 35),
    new Employee("Diana",   "HR",          60000, 30),
    new Employee("Eve",     "Marketing",   55000, 27),
    new Employee("Frank",   "Engineering", 95000, 40),
    new Employee("Grace",   "HR",          62000, 33),
    new Employee("Hank",    "Marketing",   48000, 25)
);
```

---

## 1. Group Employees by Department

```java
// Basic grouping
Map<String, List<Employee>> byDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));

byDept.forEach((dept, emps) -> {
    System.out.println("\n" + dept + ":");
    emps.forEach(e -> System.out.println("  " + e.getName() + " - " + e.getSalary()));
});
```

### Count per department
```java
Map<String, Long> countByDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));
System.out.println(countByDept);
// {Engineering=3, Marketing=3, HR=2}
```

### Average salary per department
```java
Map<String, Double> avgSalary = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.averagingDouble(Employee::getSalary)));
System.out.println(avgSalary);
// {Engineering=88333.33, Marketing=51000.0, HR=61000.0}
```

### Highest paid per department
```java
Map<String, Optional<Employee>> topByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.maxBy(Comparator.comparingDouble(Employee::getSalary))));

topByDept.forEach((dept, emp) ->
    System.out.println(dept + ": " + emp.map(Employee::getName).orElse("N/A")));
// Engineering: Frank
// Marketing: Eve
// HR: Grace
```

### Names per department (as list)
```java
Map<String, List<String>> namesByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.mapping(Employee::getName, Collectors.toList())));
System.out.println(namesByDept);
// {Engineering=[Alice, Charlie, Frank], Marketing=[Bob, Eve, Hank], HR=[Diana, Grace]}
```

---

## 2. Find Duplicates

```java
List<String> names = Arrays.asList("Alice", "Bob", "Alice", "Charlie", "Bob", "Alice", "Diana");

// Method 1: using frequency map
Map<String, Long> frequency = names.stream()
    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

List<String> duplicates = frequency.entrySet().stream()
    .filter(e -> e.getValue() > 1)
    .map(Map.Entry::getKey)
    .collect(Collectors.toList());
System.out.println(duplicates);  // [Alice, Bob]
```

```java
// Method 2: using a Set
Set<String> seen = new HashSet<>();
List<String> duplicates2 = names.stream()
    .filter(name -> !seen.add(name))  // add returns false if already present
    .distinct()
    .collect(Collectors.toList());
System.out.println(duplicates2);  // [Alice, Bob]
```

---

## 3. Frequency Maps

Count how many times each element appears:

```java
List<String> words = Arrays.asList(
    "apple", "banana", "apple", "cherry", "banana", "apple", "date"
);

// Frequency map
Map<String, Long> freq = words.stream()
    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
System.out.println(freq);
// {apple=3, banana=2, cherry=1, date=1}

// Sort by frequency descending
freq.entrySet().stream()
    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
    .forEach(e -> System.out.println(e.getKey() + ": " + e.getValue()));
// apple: 3
// banana: 2
// cherry: 1
// date: 1
```

---

## 4. Top N Elements

```java
// Top 3 highest-paid employees
List<Employee> top3 = employees.stream()
    .sorted(Comparator.comparingDouble(Employee::getSalary).reversed())
    .limit(3)
    .collect(Collectors.toList());

top3.forEach(e -> System.out.println(e.getName() + ": " + e.getSalary()));
// Frank: 95000.0
// Alice: 90000.0
// Charlie: 80000.0
```

```java
// Top 3 most frequent words
List<String> top3Words = freq.entrySet().stream()
    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
    .limit(3)
    .map(Map.Entry::getKey)
    .collect(Collectors.toList());
System.out.println(top3Words);  // [apple, banana, cherry]
```

```java
// Top earner per department
employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.maxBy(Comparator.comparingDouble(Employee::getSalary))))
    .forEach((dept, emp) ->
        System.out.println(dept + " → " + emp.map(Employee::getName).orElse("-")));
```

---

## 5. Partitioning

`partitioningBy` splits into exactly two groups: true and false.

```java
Map<Boolean, List<Employee>> seniorJunior = employees.stream()
    .collect(Collectors.partitioningBy(e -> e.getSalary() > 70000));

List<Employee> senior = seniorJunior.get(true);
List<Employee> junior = seniorJunior.get(false);

System.out.println("Senior: " + senior.stream().map(Employee::getName).collect(Collectors.toList()));
System.out.println("Junior: " + junior.stream().map(Employee::getName).collect(Collectors.toList()));
// Senior: [Alice, Charlie, Frank]
// Junior: [Bob, Diana, Eve, Grace, Hank]
```

---

## Today's Full Challenge (15 mins)

Given the employee list above, write streams to answer:

1. Which department has the highest total salary bill?
2. What is the average age of employees in each department?
3. List all employees earning below average salary

```java
// 1. Department with highest total salary
employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment,
             Collectors.summingDouble(Employee::getSalary)))
    .entrySet().stream()
    .max(Map.Entry.comparingByValue())
    .ifPresent(e -> System.out.println("Highest: " + e.getKey() + " = " + e.getValue()));

// 2. Average age per department
employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment,
             Collectors.averagingInt(Employee::getAge)))
    .forEach((dept, avg) -> System.out.println(dept + ": " + avg));

// 3. Below-average earners
double avg = employees.stream().mapToDouble(Employee::getSalary).average().orElse(0);
employees.stream()
    .filter(e -> e.getSalary() < avg)
    .map(Employee::getName)
    .forEach(System.out::println);
```

---

## Key Takeaways
- `groupingBy` + downstream collectors = powerful one-liners replacing complex loops
- `Function.identity()` = `x -> x`, useful as key in frequency maps
- Duplicate detection: frequency map `> 1` OR Set's `add()` returning false
- `partitioningBy` = special 2-group groupingBy for boolean conditions
- Chain `entrySet().stream()` on maps to further process grouped results
