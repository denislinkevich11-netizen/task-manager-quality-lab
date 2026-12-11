package by.edu.example.taskmanager.service;

import by.edu.example.taskmanager.exception.InvalidTaskDataException;
import by.edu.example.taskmanager.exception.TaskNotFoundException;
import by.edu.example.taskmanager.model.Task;
import by.edu.example.taskmanager.model.TaskPriority;
import by.edu.example.taskmanager.model.TaskStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Сервис управления задачами на основе потокобезопасного хранилища в памяти. */
@Service
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final Map<Long, Task> tasks = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong();

    /** Создаёт задачу с приоритетом NORMAL. */
    public Task create(String title, String description) {
        return create(title, description, TaskPriority.NORMAL);
    }

    /** Создаёт задачу и нормализует текстовые поля. */
    public Task create(String title, String description, TaskPriority priority) {
        if (title == null || title.isBlank()) {
            throw new InvalidTaskDataException("Название задачи не должно быть пустым");
        }

        String normalizedTitle = title.trim();
        String normalizedDescription = description == null ? "" : description.trim();
        TaskPriority effectivePriority = priority == null ? TaskPriority.NORMAL : priority;
        System.out.println("debug: negative quality gate scenario");
        log.debug("Creating task; priority={}", effectivePriority);
        long id = nextId.incrementAndGet();
        Task task = new Task(
                id,
                normalizedTitle,
                normalizedDescription,
                TaskStatus.NEW,
                effectivePriority,
                Instant.now());

        tasks.put(id, task);
        log.info("Task created: id={}, priority={}", id, effectivePriority);
        return task;
    }

    /** Возвращает все задачи в порядке возрастания идентификатора. */
    public List<Task> findAll() {
        log.debug("Loading all tasks; count={}", tasks.size());
        return tasks.values().stream()
                .sorted(Comparator.comparingLong(Task::id))
                .toList();
    }

    /** Возвращает задачи с указанным приоритетом. */
    public List<Task> findByPriority(TaskPriority priority) {
        if (priority == null) {
            throw new InvalidTaskDataException("Приоритет для фильтрации обязателен");
        }

        return tasks.values().stream()
                .filter(task -> task.priority() == priority)
                .sorted(Comparator.comparingLong(Task::id))
                .toList();
    }

    /** Возвращает задачу по идентификатору или выбрасывает доменное исключение. */
    public Task findById(long id) {
        Task task = tasks.get(id);
        if (task == null) {
            throw new TaskNotFoundException(id);
        }
        return task;
    }

    /** Изменяет состояние, сохраняя остальные поля задачи. */
    public Task changeStatus(long id, TaskStatus newStatus) {
        if (newStatus == null) {
            throw new InvalidTaskDataException("Статус задачи обязателен");
        }

        Task updated = tasks.compute(id, (key, current) -> {
            if (current == null) {
                throw new TaskNotFoundException(id);
            }
            return new Task(
                    current.id(),
                    current.title(),
                    current.description(),
                    newStatus,
                    current.priority(),
                    current.createdAt());
        });
        log.info("Task status changed: id={}, status={}", id, newStatus);
        return updated;
    }

    /** Изменяет приоритет, сохраняя остальные поля задачи. */
    public Task changePriority(long id, TaskPriority newPriority) {
        if (newPriority == null) {
            throw new InvalidTaskDataException("Приоритет задачи обязателен");
        }

        Task updated = tasks.compute(id, (key, current) -> {
            if (current == null) {
                throw new TaskNotFoundException(id);
            }
            return new Task(
                    current.id(),
                    current.title(),
                    current.description(),
                    current.status(),
                    newPriority,
                    current.createdAt());
        });
        log.info("Task priority changed: id={}, priority={}", id, newPriority);
        return updated;
    }

    /** Удаляет задачу; повторное удаление считается отсутствием ресурса. */
    public void delete(long id) {
        Task removed = tasks.remove(id);
        if (removed == null) {
            throw new TaskNotFoundException(id);
        }
        log.info("Task deleted: id={}", id);
    }
}
