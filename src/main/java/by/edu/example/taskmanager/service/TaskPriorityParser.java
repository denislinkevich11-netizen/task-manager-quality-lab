package by.edu.example.taskmanager.service;

import by.edu.example.taskmanager.exception.InvalidTaskPriorityException;
import by.edu.example.taskmanager.model.TaskPriority;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Разбирает текстовое значение приоритета задачи, поступающее из внешнего запроса.
 *
 * <p>Пустое значение параметра означает отсутствие фильтра и преобразуется в {@code null}.
 * Некорректное значение не подменяется приоритетом по умолчанию: исходная
 * {@link IllegalArgumentException} сохраняется как причина доменного исключения
 * {@link InvalidTaskPriorityException}.</p>
 */
@Component
public class TaskPriorityParser {

    /**
     * Преобразует строку в приоритет без учёта регистра.
     *
     * @param rawValue значение параметра запроса; {@code null} означает отсутствие фильтра
     * @return разобранный приоритет или {@code null}, если параметр не передан
     * @throws InvalidTaskPriorityException если значение не соответствует ни одному приоритету
     */
    public TaskPriority parse(String rawValue) {
        if (rawValue == null) {
            return null;
        }

        try {
            return TaskPriority.valueOf(rawValue.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException cause) {
            throw new InvalidTaskPriorityException(rawValue, cause);
        }
    }
}
