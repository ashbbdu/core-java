# Day 34 — Java Generics
**Supporting Topic | Time: 30–45 mins**

---

## Why Generics?

Without generics, you'd write the same code for each type, or use `Object` and lose type safety:

```java
// Without generics — unsafe
List list = new ArrayList();
list.add("Hello");
list.add(42);           // can mix types — bad
String s = (String) list.get(1);  // ClassCastException at runtime!

// With generics — type-safe
List<String> list = new ArrayList<>();
list.add("Hello");
list.add(42);           // COMPILE ERROR — won't compile
String s = list.get(0); // no cast needed — compiler knows it's String
```

---

## 1. Generic Classes

```java
// T is a type parameter — placeholder for any type
class Box<T> {
    private T value;

    public Box(T value) { this.value = value; }
    public T getValue()  { return value; }

    @Override
    public String toString() { return "Box[" + value + "]"; }
}

// Usage
Box<String>  stringBox  = new Box<>("Hello");
Box<Integer> intBox     = new Box<>(42);
Box<User>    userBox    = new Box<>(new User("Alice"));

String  s = stringBox.getValue();   // String, no cast
Integer n = intBox.getValue();      // Integer, no cast
```

### Multiple Type Parameters

```java
class Pair<A, B> {
    private final A first;
    private final B second;

    Pair(A first, B second) { this.first = first; this.second = second; }

    public A getFirst()  { return first; }
    public B getSecond() { return second; }

    @Override
    public String toString() { return "(" + first + ", " + second + ")"; }
}

Pair<String, Integer>  nameAge  = new Pair<>("Alice", 30);
Pair<String, Boolean>  status   = new Pair<>("Active", true);
```

---

## 2. Generic Methods

```java
// Method with its own type parameter
public static <T> T getFirst(List<T> list) {
    if (list.isEmpty()) throw new NoSuchElementException();
    return list.get(0);
}

// Works with any type
String first = getFirst(Arrays.asList("a", "b", "c"));  // "a"
Integer num  = getFirst(Arrays.asList(1, 2, 3));          // 1

// Swap elements
public static <T> void swap(T[] arr, int i, int j) {
    T temp = arr[i];
    arr[i] = arr[j];
    arr[j] = temp;
}

Integer[] nums = {1, 2, 3, 4, 5};
swap(nums, 0, 4);  // [5, 2, 3, 4, 1]
```

---

## 3. Bounded Type Parameters

Restrict what types can be used.

### Upper Bound: `<T extends SomeType>`

```java
// T must be Number or a subclass of Number
public static <T extends Number> double sum(List<T> list) {
    return list.stream().mapToDouble(Number::doubleValue).sum();
}

sum(Arrays.asList(1, 2, 3));          // works — Integer extends Number
sum(Arrays.asList(1.5, 2.5, 3.0));   // works — Double extends Number
sum(Arrays.asList("a", "b"));         // COMPILE ERROR — String doesn't extend Number
```

```java
// Multiple bounds
public static <T extends Comparable<T> & Cloneable> T max(T a, T b) {
    return a.compareTo(b) > 0 ? a : b;
}
```

---

## 4. Wildcards

### Upper Bounded Wildcard: `? extends T` — Read

"Some unknown type that is a T or subtype of T." Use when you only read from the collection.

```java
// Can read Numbers from a list of any Number subtype
public static double sumList(List<? extends Number> list) {
    return list.stream().mapToDouble(Number::doubleValue).sum();
}

List<Integer> ints    = Arrays.asList(1, 2, 3);
List<Double>  doubles = Arrays.asList(1.1, 2.2, 3.3);
sumList(ints);     // works
sumList(doubles);  // works

// Cannot ADD to list<? extends Number>
List<? extends Number> nums = new ArrayList<Integer>();
nums.add(42);  // COMPILE ERROR — can't add (unknown subtype)
```

### Lower Bounded Wildcard: `? super T` — Write

"Some unknown type that is T or a supertype of T." Use when you only write to the collection.

```java
public static void addNumbers(List<? super Integer> list) {
    list.add(1);    // can add Integer (or subtypes)
    list.add(2);
    // list.get(0) returns Object — reads are imprecise
}

List<Integer> ints   = new ArrayList<>();
List<Number>  nums   = new ArrayList<>();
List<Object>  objs   = new ArrayList<>();
addNumbers(ints);   // works
addNumbers(nums);   // works
addNumbers(objs);   // works
```

### PECS Rule — Producer Extends, Consumer Super

```java
// Source (producer) — use extends (you read from it)
public static <T> void copy(List<? extends T> src, List<? super T> dest) {
    for (T item : src) {
        dest.add(item);
    }
}

List<Integer> source = Arrays.asList(1, 2, 3);
List<Number>  target = new ArrayList<>();
copy(source, target);  // copies integers into number list
```

---

## 5. Generic Interface + Generic Repository

```java
// Generic CRUD repository interface
interface Repository<T, ID> {
    void save(T entity);
    Optional<T> findById(ID id);
    List<T> findAll();
    void delete(ID id);
}

// User-specific implementation
class UserRepository implements Repository<User, Long> {
    private Map<Long, User> store = new HashMap<>();

    public void save(User u) { store.put(u.getId(), u); }
    public Optional<User> findById(Long id) { return Optional.ofNullable(store.get(id)); }
    public List<User> findAll() { return new ArrayList<>(store.values()); }
    public void delete(Long id) { store.remove(id); }
}

// Product-specific — same interface, different types
class ProductRepository implements Repository<Product, String> {
    // similar implementation
}
```

This is exactly the pattern Spring Data follows with `JpaRepository<T, ID>`.

---

## 6. Type Erasure (Just Know It Exists)

At runtime, generic type information is erased. `List<String>` becomes `List` at runtime.

```java
List<String>  strings  = new ArrayList<>();
List<Integer> integers = new ArrayList<>();

// Both are just ArrayList at runtime
System.out.println(strings.getClass() == integers.getClass());  // true!
```

This is why you can't do:
```java
T obj = new T();              // can't create generic type instance
T[] arr = new T[10];          // can't create generic array
if (obj instanceof T) { }     // can't use in instanceof
```

---

## 7. Generics in Spring Boot

```java
// ResponseEntity<T> — generic HTTP response
public ResponseEntity<List<UserDTO>> getUsers() {
    return ResponseEntity.ok(userService.findAll());
}

public ResponseEntity<UserDTO> getUser(@PathVariable Long id) {
    return ResponseEntity.ok(userService.findById(id));
}

// Generic service base
public abstract class BaseService<T, ID, R extends CrudRepository<T, ID>> {
    protected final R repository;

    BaseService(R repository) { this.repository = repository; }

    public T findById(ID id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Not found: " + id));
    }
}

// JpaRepository<User, Long> — classic generic interface
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
```

---

## Today's Practice (10 mins)

```java
// Implement a generic Stack
class Stack<T> {
    private List<T> elements = new ArrayList<>();

    public void push(T item)  { elements.add(item); }
    public T pop() {
        if (isEmpty()) throw new EmptyStackException();
        return elements.remove(elements.size() - 1);
    }
    public T peek() {
        if (isEmpty()) throw new EmptyStackException();
        return elements.get(elements.size() - 1);
    }
    public boolean isEmpty()  { return elements.isEmpty(); }
    public int size()         { return elements.size(); }
}

// Test
Stack<Integer> intStack = new Stack<>();
intStack.push(1); intStack.push(2); intStack.push(3);
System.out.println(intStack.pop());   // 3
System.out.println(intStack.peek());  // 2
System.out.println(intStack.size());  // 2

Stack<String> strStack = new Stack<>();
strStack.push("Hello");
strStack.push("World");
System.out.println(strStack.pop());  // World
```

---

## Key Takeaways
- Generics = compile-time type safety without code duplication
- `<T>` = type parameter; `<T extends X>` = bounded
- `? extends T` = read from (upper bound); `? super T` = write to (lower bound)
- PECS: Producer Extends, Consumer Super
- Type erasure = generics are compile-time only; erased at runtime
- `JpaRepository<T, ID>` is generics in practice — your entity type and ID type
