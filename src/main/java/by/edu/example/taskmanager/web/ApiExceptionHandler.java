package by.edu.example.taskmanager.web;

import by.edu.example.taskmanager.dto.ApiError;
import by.edu.example.taskmanager.exception.InvalidTaskDataException;
import by.edu.example.taskmanager.exception.InvalidTaskPriorityException;
import by.edu.example.taskmanager.exception.TaskNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Optional;

/** Централизованно преобразует исключения приложения в согласованные HTTP-ответы. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(TaskNotFoundException exception) {
        log.warn("Task not found: id={}", exception.getTaskId());
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(InvalidTaskPriorityException.class)
    public ResponseEntity<ApiError> handleInvalidPriority(InvalidTaskPriorityException exception) {
        log.warn("Request rejected: invalid priority value={}", exception.getSuppliedValue());
        Throwable cause = exception.getCause();
        log.debug("Priority parsing cause type: {}",
                cause == null ? "unknown" : cause.getClass().getSimpleName());
        return error(HttpStatus.BAD_REQUEST, "Недопустимый приоритет задачи");
    }

    @ExceptionHandler(InvalidTaskDataException.class)
    public ResponseEntity<ApiError> handleInvalidTaskData(InvalidTaskDataException exception) {
        log.warn("Request rejected: {}", exception.getMessage());
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fieldError -> fieldError.getDefaultMessage())
                .orElse("Входные данные не прошли проверку");
        log.warn("Request validation failed");
        return error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        log.warn("Request parameter type mismatch: parameter={}", exception.getName());
        return error(HttpStatus.BAD_REQUEST, "Недопустимый формат параметра " + exception.getName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException exception) {
        log.warn("Request body could not be parsed");
        return error(HttpStatus.BAD_REQUEST, "Некорректное тело запроса или значение поля");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception exception) {
        // Полная трассировка сохраняется в журнале, но не раскрывается клиенту.
        log.error("Unhandled server exception", exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера");
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String message) {
        ApiError body = new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                Optional.ofNullable(message).orElse("Ошибка запроса"));
        return ResponseEntity.status(status).body(body);
    }
}
