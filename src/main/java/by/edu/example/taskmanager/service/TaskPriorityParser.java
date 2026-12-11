package by.edu.example.taskmanager.service;

import by.edu.example.taskmanager.model.TaskPriority;
import org.springframework.stereotype.Component;

// НАМЕРЕННО ИСПОРЧЕННЫЙ УЧЕБНЫЙ ФРАГМЕНТ. Исправить по отчётам анализаторов.
@Component
public class TaskPriorityParser {
    public TaskPriority parse(String rawValue) {
        if (rawValue == null) return null;
        try {
            return TaskPriority.valueOf(rawValue.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            // намеренно пустой catch: исходная причина теряется
        }
        return TaskPriority.NORMAL;
    }
}
