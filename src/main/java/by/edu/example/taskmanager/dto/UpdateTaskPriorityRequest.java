package by.edu.example.taskmanager.dto;

import by.edu.example.taskmanager.model.TaskPriority;
import jakarta.validation.constraints.NotNull;

/**
 * DTO запроса изменения приоритета задачи.
 *
 * @param priority новый приоритет задачи
 */
public record UpdateTaskPriorityRequest(
        @NotNull(message = "Приоритет задачи обязателен")
        TaskPriority priority) {
}
