package by.edu.example.taskmanager.exception;

import java.util.Objects;

/** Ошибка разбора текстового значения приоритета с сохранением исходной причины. */
public class InvalidTaskPriorityException extends RuntimeException {

    private final String suppliedValue;

    public InvalidTaskPriorityException(String suppliedValue, Throwable cause) {
        super("Недопустимый приоритет задачи: " + suppliedValue,
                Objects.requireNonNull(cause, "cause"));
        this.suppliedValue = suppliedValue;
    }

    public String getSuppliedValue() {
        return suppliedValue;
    }
}
