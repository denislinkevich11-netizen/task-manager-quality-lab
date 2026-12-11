package by.edu.example.taskmanager.exception;

/** Исключение предметной области для некорректных данных команды пользователя. */
public class InvalidTaskDataException extends RuntimeException {

    public InvalidTaskDataException(String message) {
        super(message);
    }
}
