package by.edu.example.taskmanager.service;

import by.edu.example.taskmanager.exception.InvalidTaskDataException;
import by.edu.example.taskmanager.exception.TaskNotFoundException;
import by.edu.example.taskmanager.model.Task;
import by.edu.example.taskmanager.model.TaskPriority;
import by.edu.example.taskmanager.model.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Модульные тесты предметной логики TaskService. */
class TaskServiceTest {

    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService();
    }

    @Test
    void createNormalizesTextAndAssignsDefaultPriority() {
        Task task = service.create("  Prepare quality gate  ", "  CI and tests  ");
        assertEquals("Prepare quality gate", task.title());
        assertEquals("CI and tests", task.description());
        assertEquals(TaskPriority.NORMAL, task.priority());
        assertEquals(TaskStatus.NEW, task.status());
        assertNotNull(task.createdAt());
    }

    @Test
    void createAcceptsExplicitPriority() {
        Task task = service.create("Release", "", TaskPriority.HIGH);
        assertEquals(TaskPriority.HIGH, task.priority());
    }

    @Test
    void createRejectsNullOrBlankTitle() {
        assertThrows(InvalidTaskDataException.class, () -> service.create(null, ""));
        assertThrows(InvalidTaskDataException.class, () -> service.create("  ", ""));
    }

    @Test
    void findAllReturnsTasksInIdOrder() {
        Task first = service.create("First", "");
        Task second = service.create("Second", "");
        List<Task> result = service.findAll();
        assertEquals(List.of(first.id(), second.id()), result.stream().map(Task::id).toList());
    }

    @Test
    void findByPriorityReturnsOnlyMatchingTasks() {
        Task low = service.create("Low", "", TaskPriority.LOW);
        service.create("High", "", TaskPriority.HIGH);
        List<Task> result = service.findByPriority(TaskPriority.LOW);
        assertEquals(List.of(low.id()), result.stream().map(Task::id).toList());
        assertTrue(result.stream().allMatch(task -> task.priority() == TaskPriority.LOW));
    }

    @Test
    void findByIdThrowsDomainExceptionForUnknownId() {
        assertThrows(TaskNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void changesPreserveUnrelatedTaskFields() {
        Task created = service.create("Review", "Document", TaskPriority.LOW);
        Task statusChanged = service.changeStatus(created.id(), TaskStatus.IN_PROGRESS);
        Task priorityChanged = service.changePriority(created.id(), TaskPriority.HIGH);
        assertEquals(TaskStatus.IN_PROGRESS, priorityChanged.status());
        assertEquals(TaskPriority.HIGH, priorityChanged.priority());
        assertEquals(created.title(), priorityChanged.title());
        assertEquals(created.createdAt(), priorityChanged.createdAt());
        assertEquals(TaskStatus.IN_PROGRESS, statusChanged.status());
    }

    @Test
    void deleteRemovesTaskAndSecondDeleteFails() {
        Task task = service.create("Delete me", "");
        service.delete(task.id());
        assertTrue(service.findAll().isEmpty());
        assertThrows(TaskNotFoundException.class, () -> service.delete(task.id()));
    }
}
