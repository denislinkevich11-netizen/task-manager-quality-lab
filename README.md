# Task Manager: статический анализ, исключения и логирование

Учебный проект лабораторной работы по качеству Java-кода. Исходная версия Task Manager
(Java 21, Spring Boot 3.5.16, Maven, REST API `/api/tasks`) прошла через статический анализ
Checkstyle, PMD и SpotBugs, исправление дефектов, переработку исключений, настройку
SLF4J + Logback и CI quality gate в GitHub Actions.

Автор: Денис Линкевич.

## Требования

- Windows 10/11;
- JDK 21 (`java -version` должен показывать 21);
- Apache Maven 3.8.9+ (`mvn -version` должен показывать Java 21);
- Git.

Если в системе установлено несколько JDK, перед сборкой проверьте:

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
mvn -version
```

## Сборка и проверки

```powershell
# Модульные и интеграционные тесты
mvn -B -ntp clean verify

# Полный quality gate: тесты + Checkstyle + PMD + SpotBugs
mvn -B -ntp -Pquality-gate clean verify
```

Отчёты после сборки:

- `target/checkstyle-result.xml`, `target/reports/checkstyle.html`;
- `target/pmd.xml`, `target/reports/pmd.html`;
- `target/spotbugsXml.xml`;
- `target/surefire-reports/`, `target/failsafe-reports/`;
- `target/site/jacoco/index.html`.

Исходные и итоговые отчёты сохранены в `docs/reports/baseline/` и `docs/reports/final/`.

## Исправленные дефекты

| Класс | Дефект | Исправление |
|---|---|---|
| `TaskPriorityParser` | Пустой `catch`, потеря исходной причины | `InvalidTaskPriorityException(rawValue, cause)` |
| `TaskPriorityParser` | `toUpperCase()` без локали | `toUpperCase(Locale.ROOT)` |
| `TaskPriorityParser` | Отсутствовал Javadoc типа | Добавлено описание класса и метода |
| `TaskService` | Сравнение строк через `==` | Проверка `title == null || title.isBlank()` |
| `TaskService` | `System.out.println` | Параметризованный `log.debug(...)` / `log.info(...)` |
| `TaskService` | Возможный `NullPointerException` для `null` | Явная проверка `null` и пробелов |
| `ApiExceptionHandler` | Потенциальный NPE при отсутствии `cause` | Безопасное извлечение типа причины |

Цепочка причин: `InvalidTaskPriorityException -> IllegalArgumentException` сохраняется
и проверяется тестом `TaskPriorityParserTest.wrapsOriginalParsingExceptionAsCause`.

## REST API и коды ошибок

| Сценарий | Ответ |
|---|---|
| `GET /api/tasks` | 200, список задач |
| `GET /api/tasks?priority=HIGH` | 200, фильтр по приоритету |
| `GET /api/tasks?priority=URGENT` | 400, `InvalidTaskPriorityException` |
| `GET /api/tasks/{id}` для неизвестного id | 404, `TaskNotFoundException` |
| Некорректное тело запроса | 400 |
| Непредвиденная ошибка | 500, безопасное сообщение без stack trace |

## Логирование

- `JulLoggingDemo` — изолированная демонстрация `java.util.logging`:
  `java -cp target\classes by.edu.example.taskmanager.logging.JulLoggingDemo`.
- Основное приложение использует SLF4J + Logback.
- Конфигурация: `src/main/resources/logback-spring.xml`.
- Текущий журнал: `logs/task-manager.log`.
- Архивы: `logs/archive/task-manager.%d.%i.log.gz`.
- Переменные окружения: `LOG_DIR`, `APP_LOG_LEVEL`, `LOG_MAX_FILE_SIZE`.
- `RequestCorrelationFilter` кладёт `X-Request-Id` в MDC и очищает его в `finally`.

Проверка ротации:

```powershell
$env:LOG_DIR = 'logs-lab'
$env:LOG_MAX_FILE_SIZE = '10KB'
$env:APP_LOG_LEVEL = 'DEBUG'
mvn spring-boot:run
```

Во втором окне создайте 300 задач POST-запросами; в `logs-lab/archive` появятся `.gz`-архивы.
Примеры вывода и архивов сохранены в `docs/reports/evidence/`.

## CI

Workflow: `.github/workflows/quality.yml`.

- запуск на `push` в `main` и `feature/**`, на `pull_request` в `main`, вручную;
- `windows-latest`, Temurin JDK 21, Maven cache;
- команда `mvn -B -ntp -Pquality-gate clean verify`;
- артефакт `java-quality-reports` загружается даже при ошибке.

Ссылка на запуски:
<https://github.com/denislinkevich11-netizen/task-manager-quality-lab/actions>

## Документация

- `docs/REPORT.docx` — оформленный отчёт для сдачи (30 страниц, шаблон БГУИР);
- `docs/REPORT_final.pdf` — PDF-версия отчёта;
- `docs/reports/` — исходные и итоговые отчёты анализаторов, логи, скриншоты
  и подтверждения выполнения работы.

В отчёте предусмотрены поля для номера группы: `студент гр. ______` на титульном
листе и `группа ______` в протоколе приложения Б. Перед сдачей их нужно заполнить.
