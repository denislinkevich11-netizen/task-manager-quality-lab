package by.edu.example.taskmanager.dto;

import java.time.Instant;

/**
 * Единый формат ответа REST API при возникновении ошибки.
 *
 * @param timestamp момент формирования ответа
 * @param status HTTP-статус ответа
 * @param error краткое текстовое описание статуса
 * @param message безопасное для клиента сообщение
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message) {
}
