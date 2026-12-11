package by.edu.example.taskmanager.service;

import by.edu.example.taskmanager.exception.InvalidTaskPriorityException;
import by.edu.example.taskmanager.model.TaskPriority;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Проверки разбора параметра приоритета и сохранения причины исключения. */
class TaskPriorityParserTest {

    private final TaskPriorityParser parser = new TaskPriorityParser();

    @Test
    void parsesCaseInsensitivePriority() {
        assertEquals(TaskPriority.HIGH, parser.parse(" high "));
    }

    @Test
    void returnsNullWhenParameterIsAbsent() {
        assertNull(parser.parse(null));
    }

    @Test
    void wrapsOriginalParsingExceptionAsCause() {
        InvalidTaskPriorityException exception = assertThrows(
                InvalidTaskPriorityException.class,
                () -> parser.parse("URGENT"));
        assertNotNull(exception.getCause());
        assertEquals(IllegalArgumentException.class, exception.getCause().getClass());
        assertEquals("URGENT", exception.getSuppliedValue());
    }
}
