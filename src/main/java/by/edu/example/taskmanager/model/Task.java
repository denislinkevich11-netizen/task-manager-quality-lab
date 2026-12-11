package by.edu.example.taskmanager.model;

import java.time.Instant;

/**
 * Неизменяемая модель задачи.
 *
 * @param id идентификатор задачи
 * @param title название задачи
 * @param description описание задачи
 * @param status текущее состояние задачи
 * @param priority приоритет задачи
 * @param createdAt момент создания задачи
 */
public record Task(
        long id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        Instant createdAt) {
}
