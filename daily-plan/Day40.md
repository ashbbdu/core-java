# Day 40 — Mock Spring Boot Service: Full Java Simulation
**Integration Day | Time: 30–45 mins**

---

## Today's Goal

Write a complete simulation of a Spring Boot service layer using pure Java. No Spring — but structured exactly like Spring. When you open Spring Boot after this, you'll recognize every piece.

---

## The Application: Task Management API

Entities, DTOs, Repository, Service, Global Exception Handler — all in pure Java.

---

## 1. Entities

```java
import java.time.*;
import java.util.*;

enum Priority { LOW, MEDIUM, HIGH }
enum Status   { TODO, IN_PROGRESS, DONE, CANCELLED }

class Task {
    private Long id;
    private String title;
    private String description;
    private Priority priority;
    private Status status;
    private String assigneeId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDate dueDate;

    Task(Long id, String title, String description, Priority priority,
         String assigneeId, LocalDate dueDate) {
        this.id          = id;
        this.title       = title;
        this.description = description;
        this.priority    = priority;
        this.status      = Status.TODO;
        this.assigneeId  = assigneeId;
        this.dueDate     = dueDate;
        this.createdAt   = LocalDateTime.now();
        this.updatedAt   = LocalDateTime.now();
    }

    // Getters (imagine Lombok @Getter here)
    public Long getId()          { return id; }
    public String getTitle()     { return title; }
    public Priority getPriority() { return priority; }
    public Status getStatus()    { return status; }
    public String getAssigneeId(){ return assigneeId; }
    public LocalDate getDueDate(){ return dueDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    // "Setters" return new object (immutability-friendly)
    public void setStatus(Status s)      { this.status = s; this.updatedAt = LocalDateTime.now(); }
    public void setTitle(String t)       { this.title = t; this.updatedAt = LocalDateTime.now(); }
    public void setAssigneeId(String a)  { this.assigneeId = a; this.updatedAt = LocalDateTime.now(); }

    @Override
    public String toString() {
        return String.format("Task[%d: %s | %s | %s]", id, title, status, priority);
    }
}
```

---

## 2. DTOs (Request + Response)

```java
// Request DTO
class CreateTaskRequest {
    private String title;
    private String description;
    private Priority priority;
    private String assigneeId;
    private LocalDate dueDate;

    // Constructor, getters...
    CreateTaskRequest(String title, String description, Priority priority,
                      String assigneeId, LocalDate dueDate) {
        this.title = title; this.description = description;
        this.priority = priority; this.assigneeId = assigneeId; this.dueDate = dueDate;
    }

    public String getTitle()       { return title; }
    public String getDescription() { return description; }
    public Priority getPriority()  { return priority; }
    public String getAssigneeId()  { return assigneeId; }
    public LocalDate getDueDate()  { return dueDate; }
}

// Response DTO
record TaskDTO(Long id, String title, String description, String priority,
               String status, String assigneeId, String dueDate, String createdAt) {

    static TaskDTO from(Task t) {
        return new TaskDTO(
            t.getId(), t.getTitle(), "...",
            t.getPriority().name(),
            t.getStatus().name(),
            t.getAssigneeId(),
            t.getDueDate() != null ? t.getDueDate().toString() : null,
            t.getCreatedAt().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        );
    }
}
```

---

## 3. Exceptions

```java
class AppException extends RuntimeException {
    AppException(String msg) { super(msg); }
}

class TaskNotFoundException extends AppException {
    TaskNotFoundException(Long id) { super("Task not found: " + id); }
}

class ValidationException extends AppException {
    private final List<String> errors;
    ValidationException(List<String> errors) {
        super("Validation failed: " + String.join(", ", errors));
        this.errors = errors;
    }
    public List<String> getErrors() { return errors; }
}
```

---

## 4. Repository

```java
interface TaskRepository {
    Task save(Task task);
    Optional<Task> findById(Long id);
    List<Task> findAll();
    List<Task> findByAssigneeId(String assigneeId);
    List<Task> findByStatus(Status status);
    void delete(Long id);
}

class InMemoryTaskRepository implements TaskRepository {
    private final Map<Long, Task> store = new HashMap<>();
    private long nextId = 1;

    public Task save(Task task) {
        if (task.getId() == null) {
            // new task — handled separately (factory style)
        }
        store.put(task.getId(), task);
        return task;
    }

    public Task saveNew(CreateTaskRequest req) {
        Task task = new Task(nextId++, req.getTitle(), req.getDescription(),
            req.getPriority(), req.getAssigneeId(), req.getDueDate());
        store.put(task.getId(), task);
        return task;
    }

    public Optional<Task> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Task> findAll() { return new ArrayList<>(store.values()); }

    public List<Task> findByAssigneeId(String assigneeId) {
        return store.values().stream()
            .filter(t -> assigneeId.equals(t.getAssigneeId()))
            .collect(Collectors.toList());
    }

    public List<Task> findByStatus(Status status) {
        return store.values().stream()
            .filter(t -> status == t.getStatus())
            .collect(Collectors.toList());
    }

    public void delete(Long id) { store.remove(id); }
}
```

---

## 5. Service

```java
class TaskService {
    private final TaskRepository repo;

    TaskService(TaskRepository repo) { this.repo = repo; }  // DI via constructor

    // Create — validate, save, return DTO
    public TaskDTO create(CreateTaskRequest req) {
        List<String> errors = new ArrayList<>();
        if (req.getTitle() == null || req.getTitle().isBlank())
            errors.add("title is required");
        if (req.getPriority() == null)
            errors.add("priority is required");
        if (req.getDueDate() != null && req.getDueDate().isBefore(LocalDate.now()))
            errors.add("dueDate cannot be in the past");
        if (!errors.isEmpty())
            throw new ValidationException(errors);

        Task saved = ((InMemoryTaskRepository) repo).saveNew(req);
        return TaskDTO.from(saved);
    }

    // Get by ID — throws if not found
    public TaskDTO getById(Long id) {
        Task task = repo.findById(id)
            .orElseThrow(() -> new TaskNotFoundException(id));
        return TaskDTO.from(task);
    }

    // Get all with optional filters
    public List<TaskDTO> getAll(String status, String priority) {
        return repo.findAll().stream()
            .filter(t -> status   == null || t.getStatus().name().equalsIgnoreCase(status))
            .filter(t -> priority == null || t.getPriority().name().equalsIgnoreCase(priority))
            .sorted(Comparator.comparing(Task::getCreatedAt).reversed())
            .map(TaskDTO::from)
            .collect(Collectors.toList());
    }

    // Update status
    public TaskDTO updateStatus(Long id, String newStatus) {
        Task task = repo.findById(id)
            .orElseThrow(() -> new TaskNotFoundException(id));

        Status status;
        try {
            status = Status.valueOf(newStatus.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException(List.of("Invalid status: " + newStatus));
        }

        task.setStatus(status);
        repo.save(task);
        return TaskDTO.from(task);
    }

    // Assign to user
    public TaskDTO assign(Long taskId, String userId) {
        Task task = repo.findById(taskId)
            .orElseThrow(() -> new TaskNotFoundException(taskId));
        task.setAssigneeId(userId);
        repo.save(task);
        return TaskDTO.from(task);
    }

    // Analytics
    public Map<String, Long> countByStatus() {
        return repo.findAll().stream()
            .collect(Collectors.groupingBy(
                t -> t.getStatus().name(),
                Collectors.counting()));
    }

    public Map<String, Long> countByPriority() {
        return repo.findAll().stream()
            .collect(Collectors.groupingBy(
                t -> t.getPriority().name(),
                Collectors.counting()));
    }

    public List<TaskDTO> getOverdueTasks() {
        LocalDate today = LocalDate.now();
        return repo.findAll().stream()
            .filter(t -> t.getDueDate() != null)
            .filter(t -> t.getDueDate().isBefore(today))
            .filter(t -> t.getStatus() != Status.DONE && t.getStatus() != Status.CANCELLED)
            .map(TaskDTO::from)
            .collect(Collectors.toList());
    }
}
```

---

## 6. Running It All

```java
public class App {
    public static void main(String[] args) {
        // Wire up (Spring does this via @Autowired)
        TaskRepository repo = new InMemoryTaskRepository();
        TaskService service = new TaskService(repo);

        // Create tasks
        TaskDTO t1 = service.create(new CreateTaskRequest(
            "Design API", "Design REST API", Priority.HIGH, "U001",
            LocalDate.now().plusDays(7)));

        TaskDTO t2 = service.create(new CreateTaskRequest(
            "Write Tests", "Unit + Integration", Priority.MEDIUM, "U002",
            LocalDate.now().plusDays(3)));

        TaskDTO t3 = service.create(new CreateTaskRequest(
            "Deploy to Prod", "Prod deployment", Priority.HIGH, "U001",
            LocalDate.now().plusDays(14)));

        System.out.println("Created: " + t1);

        // Get by ID
        TaskDTO found = service.getById(1L);
        System.out.println("Found: " + found.title());

        // Update status
        service.updateStatus(1L, "IN_PROGRESS");

        // Analytics
        System.out.println("\nStatus counts: " + service.countByStatus());
        System.out.println("Priority counts: " + service.countByPriority());

        // Filter
        System.out.println("\nHigh priority tasks:");
        service.getAll(null, "HIGH").forEach(t -> System.out.println("  " + t.title()));

        // Exception handling
        try {
            service.getById(999L);
        } catch (TaskNotFoundException e) {
            System.out.println("\nCaught: " + e.getMessage());
        }

        try {
            service.create(new CreateTaskRequest("", null, null, null, null));
        } catch (ValidationException e) {
            System.out.println("Validation errors: " + e.getErrors());
        }
    }
}
```

---

## Spring Boot Mapping

| This Code | Spring Boot Equivalent |
|-----------|----------------------|
| `TaskRepository` interface | `JpaRepository<Task, Long>` |
| `InMemoryTaskRepository` | Spring Data generates this |
| `TaskService` + constructor DI | `@Service` + `@Autowired` |
| `ValidationException` | `MethodArgumentNotValidException` from `@Valid` |
| `TaskNotFoundException` | `@ResponseStatus(NOT_FOUND)` on exception |
| `App.main()` wiring | Spring's IoC container |
| Exception catching in `main()` | `@ControllerAdvice` handler |

---

## Key Takeaways
- This is the complete service layer structure you'll use in Spring Boot every day
- Exception hierarchy + Optional + Day7 work together seamlessly
- DI via constructor keeps everything testable
- DTOs separate internal model from API response
- Validation in service method, specific exceptions for each failure type
