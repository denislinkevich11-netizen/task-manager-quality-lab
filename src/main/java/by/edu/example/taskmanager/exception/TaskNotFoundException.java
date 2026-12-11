package by.edu.example.taskmanager.exception;

/** Исключение предметной области для обращения к отсутствующей задаче. */
public class TaskNotFoundException extends RuntimeException {

    private final long taskId;

    public TaskNotFoundException(long taskId) {
        super("Задача с идентификатором " + taskId + " не найдена");
        this.taskId = taskId;
    }

    public long getTaskId() {
        return taskId;
    }
}
