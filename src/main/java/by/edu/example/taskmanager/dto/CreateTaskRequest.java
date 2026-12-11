package by.edu.example.taskmanager.dto;

import by.edu.example.taskmanager.model.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO запроса создания задачи. При отсутствии priority используется NORMAL.
 *
 * @param title название задачи
 * @param description описание задачи
 * @param priority приоритет задачи; null означает NORMAL
 */
public record CreateTaskRequest(
        @NotBlank(message = "Название задачи не должно быть пустым")
        @Size(max = 120, message = "Название не должно превышать 120 символов")
        String title,

        @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
        String description,

        TaskPriority priority) {

    /** Совместимый конструктор для запросов без явно заданного приоритета. */
    public CreateTaskRequest(String title, String description) {
        this(title, description, null);
    }
}
