package by.edu.example.taskmanager.logging;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Изолированный пример стандартного Java Util Logging (JUL) без сторонних библиотек. */
public final class JulLoggingDemo {

    private static final Logger LOGGER = Logger.getLogger(JulLoggingDemo.class.getName());

    private JulLoggingDemo() {
    }

    public static void main(String[] args) {
        ConsoleHandler handler = new ConsoleHandler();
        handler.setLevel(Level.ALL);
        handler.setFormatter(new SimpleFormatter());
        LOGGER.setUseParentHandlers(false);
        LOGGER.setLevel(Level.ALL);
        LOGGER.addHandler(handler);

        try {
            LOGGER.info("JUL: application started");
            LOGGER.log(Level.WARNING, "JUL: demonstration warning");
            LOGGER.log(Level.SEVERE, "JUL: exception example", new IllegalStateException("demo"));
        } finally {
            handler.flush();
            handler.close();
            LOGGER.removeHandler(handler);
        }
    }
}
