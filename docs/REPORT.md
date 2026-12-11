# Отчёт по лабораторной работе

## «Статический анализ и улучшение качества Java-кода: исключения и логирование»

**Студент:** Денис Линкевич  
**Группа:** ____________________  
**Дата выполнения:** 11.12.2026  
**Рабочая станция:** Windows 11, JDK 21.0.13.1 (Temurin), Apache Maven 3.9.9, Git 2.55.0  
**Репозиторий:** <https://github.com/denislinkevich11-netizen/task-manager-quality-lab>

---

## 1. Цель и задачи работы

Цель — сформировать практические навыки оценки и повышения качества Java-кода:
выявлять нарушения стиля, потенциальные дефекты и code smells с помощью статического
анализа, проектировать доменные исключения и цепочки причин, настраивать прикладное
журналирование и включать автоматические проверки в CI.

Задачи:

1. зафиксировать исходное состояние проекта и падающие тесты;
2. настроить Checkstyle, PMD и SpotBugs, получить отчёты и классифицировать замечания;
3. исправить намеренно внесённые дефекты;
4. переработать обработку исключений и REST-ошибок;
5. сравнить JUL и SLF4J + Logback, настроить уровни, файл, ротацию и MDC;
6. добавить quality gate в GitHub Actions и проверить успешный и отрицательный сценарии.

---

## 2. Исходное состояние проекта

Стартовая версия зафиксирована коммитом `9a05d25` («chore: initial student starter
state with intentional defects»). Проект: Java 21, Spring Boot 3.5.16, Maven,
REST API `/api/tasks`, in-memory хранилище `ConcurrentHashMap`.

### 2.1. Исходный запуск тестов

Команда:

```powershell
mvn -B -ntp clean test
```

Результат: **11 модульных тестов, 2 падения**.

| Тест | Симптом | Причина |
|---|---|---|
| `TaskPriorityParserTest.wrapsOriginalParsingExceptionAsCause` | `InvalidTaskPriorityException` не выброшен | пустой `catch` подменял ошибку значением `NORMAL` |
| `TaskServiceTest.createRejectsNullOrBlankTitle` | вместо доменного исключения возник `NullPointerException` | проверка `title == ""` не отсекала `null`, затем вызывался `title.trim()` |

Дополнительно `mvn clean verify -Dmaven.test.failure.ignore=true` показал
**5 интеграционных тестов, 1 ошибка**: `TaskControllerIT.invalidPriorityReturnsBadRequest`
ожидал HTTP 400 и тело `ApiError`, а получал HTTP 200 со списком задач.

### 2.2. Исходные отчёты статического анализа

Команда:

```powershell
mvn -B -ntp -DskipTests clean compile checkstyle:checkstyle pmd:pmd spotbugs:spotbugs
```

| Инструмент | Количество | Правило | Файл и строка | Риск |
|---|---:|---|---|---|
| Checkstyle 14.4.0 | 1 | `MissingJavadocType` | `TaskPriorityParser.java:7` | отсутствие контракта класса, снижение сопровождаемости |
| PMD 7.17.0 | 4 | `UseLocaleWithCaseConversions` | `TaskPriorityParser.java:12` | результат зависит от локали среды |
| PMD 7.17.0 | 4 | `EmptyCatchBlock` | `TaskPriorityParser.java:13` | ошибка ввода подавляется, причина теряется |
| PMD 7.17.0 | 4 | `UseEqualsToCompareStrings` | `TaskService.java:35` | сравнение ссылок вместо содержимого строк |
| PMD 7.17.0 | 4 | `SystemPrintln` | `TaskService.java:39` | нет уровней, фильтрации и контекста запроса |
| SpotBugs 4.10.5.0 | 1 | `ES_COMPARING_PARAMETER_STRING_WITH_EQ` | `TaskService.create` | потенциально неверная проверка строки |

Исходные XML/HTML-отчёты сохранены в `docs/reports/baseline/raw/`, журналы запусков —
в `docs/reports/baseline/*.log`.

### 2.3. Классификация дефектов

- **Нарушение стиля:** отсутствие Javadoc у `TaskPriorityParser`.
- **Потенциальные баги:** сравнение строк через `==`, возможный `NullPointerException`
  при `title == null`, потеря исходного исключения.
- **Code smell / слабая эксплуатационная практика:** пустой `catch`, `System.out.println`
  вместо логгера, преобразование регистра без `Locale.ROOT`.
- **Дефекты контракта REST:** некорректный приоритет возвращал 200 вместо 400.

---

## 3. Внесённые исправления

### 3.1. `TaskPriorityParser`

Было:

```java
public TaskPriority parse(String rawValue) {
    if (rawValue == null) return null;
    try {
        return TaskPriority.valueOf(rawValue.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
        // намеренно пустой catch
    }
    return TaskPriority.NORMAL;
}
```

Стало:

```java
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
```

Что изменилось:

- добавлен Javadoc класса и метода;
- `toUpperCase(Locale.ROOT)` устраняет зависимость от локали;
- пустой `catch` заменён преобразованием исключения с сохранением `cause`;
- некорректное значение больше не подменяется `NORMAL`.

### 3.2. `TaskService`

Было:

```java
if (title == "") {
    throw new InvalidTaskDataException("Название задачи не должно быть пустым");
}
System.out.println("Creating task");
String normalizedTitle = title.trim();
```

Стало:

```java
if (title == null || title.isBlank()) {
    throw new InvalidTaskDataException("Название задачи не должно быть пустым");
}
String normalizedTitle = title.trim();
String normalizedDescription = description == null ? "" : description.trim();
TaskPriority effectivePriority = priority == null ? TaskPriority.NORMAL : priority;
log.debug("Creating task; priority={}", effectivePriority);
```

Что изменилось:

- проверка `null` и пробелов выполнена до `trim()`, поэтому NPE исключён;
- `System.out.println` удалён, используется параметризованный SLF4J;
- сообщения о создании, изменении и удалении задачи пишутся на уровне `INFO`,
  диагностические подробности — на `DEBUG`.

### 3.3. `ApiExceptionHandler`

- `TaskNotFoundException` → HTTP 404, `WARN`;
- `InvalidTaskDataException` и `InvalidTaskPriorityException` → HTTP 400, `WARN`;
- `MethodArgumentNotValidException`, `MethodArgumentTypeMismatchException`,
  `HttpMessageNotReadableException` → HTTP 400;
- любой другой `Exception` → HTTP 500, полная трассировка один раз через
  `log.error("Unhandled server exception", exception)`, клиенту — безопасное сообщение.

Дополнительно устранён потенциальный NPE при логировании типа причины:
`exception.getCause()` проверяется на `null`.

### 3.4. Итоговая таблица исправлений

| Класс | Изменение | Подтверждение |
|---|---|---|
| `TaskPriorityParser` | Javadoc, `Locale.ROOT`, `InvalidTaskPriorityException` с cause | PMD/Checkstyle — 0, тест на `getCause()` |
| `TaskService` | `null`/`isBlank()`, SLF4J вместо `System.out` | PMD/SpotBugs — 0, unit-тесты |
| `ApiExceptionHandler` | Явные HTTP-коды, WARN/ERROR, защита от NPE | интеграционные тесты 400/404/500 |
| `InvalidTaskPriorityException` | `super(message, cause)` | `getCause() instanceof IllegalArgumentException` |

---

## 4. Исключения и цепочка причин

Иерархия доменных исключений:

```text
RuntimeException
├── TaskNotFoundException        (taskId, HTTP 404)
├── InvalidTaskDataException     (HTTP 400)
└── InvalidTaskPriorityException (suppliedValue + cause, HTTP 400)
```

Сценарий:

```text
GET /api/tasks?priority=URGENT
  -> TaskController
  -> TaskPriorityParser.parse("URGENT")
  -> TaskPriority.valueOf("URGENT") -> IllegalArgumentException
  -> InvalidTaskPriorityException(rawValue, cause)
  -> ApiExceptionHandler -> HTTP 400 + ApiError
```

Проверка цепочки причин:

```java
InvalidTaskPriorityException exception = assertThrows(
        InvalidTaskPriorityException.class,
        () -> parser.parse("URGENT"));
assertNotNull(exception.getCause());
assertEquals(IllegalArgumentException.class, exception.getCause().getClass());
assertEquals("URGENT", exception.getSuppliedValue());
```

Результат: `getCause()` возвращает исходную `IllegalArgumentException`, клиент получает
HTTP 400 и безопасное сообщение, полная диагностика остаётся в журнале.

---

## 5. Логирование

### 5.1. JUL

Команда:

```powershell
java -cp target\classes by.edu.example.taskmanager.logging.JulLoggingDemo
```

Фрагмент вывода:

```text
INFO: JUL: application started
WARNING: JUL: demonstration warning
SEVERE: JUL: exception example
java.lang.IllegalStateException: demo
    at by.edu.example.taskmanager.logging.JulLoggingDemo.main(JulLoggingDemo.java:27)
```

Класс изолирован от основного приложения и не смешивается с Logback. Полный вывод —
`docs/reports/jul-demo.log`.

### 5.2. SLF4J + Logback

Основное приложение использует `org.slf4j.LoggerFactory` и `logback-spring.xml`:

| Элемент | Назначение |
|---|---|
| `CONSOLE` | вывод в консоль |
| `ROLLING_FILE` | файл `logs/task-manager.log` |
| `SizeAndTimeBasedRollingPolicy` | ротация по размеру и дате |
| `maxFileSize` | `${LOG_MAX_FILE_SIZE:-10MB}` |
| `maxHistory` | 14 периодов |
| `totalSizeCap` | 200 MB |
| `fileNamePattern` | `logs/archive/task-manager.%d.%i.log.gz` |
| Pattern | дата, уровень, поток, `requestId`, логгер, сообщение |

Переменные окружения: `LOG_DIR`, `APP_LOG_LEVEL`, `LOG_MAX_FILE_SIZE`.

### 5.3. MDC и X-Request-Id

`RequestCorrelationFilter`:

1. принимает `X-Request-Id` только если он соответствует `[A-Za-z0-9._-]{1,64}`;
2. иначе генерирует короткий UUID;
3. кладёт значение в `MDC` и возвращает в заголовке ответа;
4. в `finally` вызывает `MDC.remove("requestId")`, чтобы значение не попало
   в следующий запрос на переиспользуемом потоке.

Пример из `logs/task-manager.log`:

```text
... INFO  [http-nio-8080-exec-4] [requestId=demo-req-create] ... Task created: id=1, priority=HIGH
... WARN  [http-nio-8080-exec-6] [requestId=demo-req-400] ... Request rejected: invalid priority value=URGENT
... WARN  [http-nio-8080-exec-7] [requestId=d5931f02] ... Task not found: id=999999
```

Запрос с `X-Request-Id: demo-req-400` дал ровно одну запись с этим идентификатором;
следующий независимый запрос получил другой `requestId` (`d5931f02`, затем `eaf6b4d2`),
что подтверждает очистку MDC. Выписка — `docs/reports/evidence/runtime-log-excerpt.log`.

### 5.4. Ротация

Запуск с `LOG_DIR=logs-lab`, `LOG_MAX_FILE_SIZE=10KB`, `APP_LOG_LEVEL=DEBUG`.
После 300 POST-запросов в `logs-lab/archive` появились архивы:

```text
task-manager.2026-12-11.0.log.gz   1527 bytes
task-manager.2026-12-11.1.log.gz   1017 bytes
task-manager.2026-12-11.2.log.gz   1019 bytes
task-manager.2026-12-11.3.log.gz   1032 bytes
task-manager.2026-12-11.4.log.gz   1002 bytes
task-manager.2026-12-11.5.log.gz   1028 bytes
task-manager.2026-12-11.6.log.gz   1027 bytes
task-manager.2026-12-11.7.log.gz   1018 bytes
```

Примеры архивов и распакованный фрагмент сохранены в
`docs/reports/evidence/rotation/`. Текущий журнал после ротации содержит записи
`DEBUG`/`INFO`/`WARN` с `requestId`.

---

## 6. Результаты тестирования

Команда:

```powershell
mvn -B -ntp -Pquality-gate clean verify
```

| Набор | Тестов | Успешно | Ошибок | Пропущено |
|---|---:|---:|---:|---:|
| Модульные (`surefire`) | 11 | 11 | 0 | 0 |
| Интеграционные (`failsafe`) | 5 | 5 | 0 | 0 |
| **Итого** | **16** | **16** | **0** | **0** |

Покрытие JaCoCo: инструкции — 77,6 %, ветви — 65,8 %, строки — 77,2 %.
Отчёт: `docs/reports/final/raw/jacoco/index.html`.

### 6.1. Итоговые показатели анализаторов

| Инструмент | Нарушений | Результат |
|---|---:|---|
| Checkstyle | 0 | `You have 0 Checkstyle violations` |
| PMD | 0 | `BUILD SUCCESS` |
| SpotBugs | 0 | `No errors/warnings found` |

Итоговые отчёты: `docs/reports/final/raw/`.

---

## 7. CI quality gate в GitHub Actions

Workflow `.github/workflows/quality.yml`:

- события: `push` в `main` и `feature/**`, `pull_request` в `main`, `workflow_dispatch`;
- runner `windows-latest`, Temurin JDK 21, кэш Maven;
- шаг `mvn -B -ntp -Pquality-gate clean verify`;
- артефакт `java-quality-reports` загружается при `always()`.

### 7.1. Успешный запуск

- Run: <https://github.com/denislinkevich11-netizen/task-manager-quality-lab/actions/runs/48868973859>
- Коммит: `a5fa138` («fix: repair string comparison, blank validation, priority parsing and logging defects»)
- Статус: **Success**, длительность 1 м 30 с.
- Артефакт: `java-quality-reports` (532 KB) — Checkstyle, PMD, SpotBugs, Surefire,
  Failsafe, JaCoCo. Скриншот: `docs/reports/evidence/screenshots/green-run.png`.

Дополнительный зелёный прогон на коммите `ece95d8` (документация):
<https://github.com/denislinkevich11-netizen/task-manager-quality-lab/actions/runs/48869265289>.

### 7.2. Отрицательный сценарий

В ветке `feature/negative-gate-test` в `TaskService` временно добавлен
`System.out.println("debug: negative quality gate scenario")`. Ожидаемый результат —
падение quality gate на шаге статического анализа, артефакт с отчётом всё равно
загружается.

- Run: <https://github.com/denislinkevich11-netizen/task-manager-quality-lab/actions/runs/48869296148>
- Коммит: `c7cf1b8` («test: negative quality gate scenario with System.out.println»)
- Статус: **Failure**, шаг «Run unit tests, integration tests and quality gate»;
  шаг «Upload quality and test reports» завершился успешно.
- Причина: `PMD Failure: TaskService:42 Rule:SystemPrintln Priority:2 Usage of System.out/err`;
  `PMD 7.17.0 has found 1 violation`.
- Артефакт: `java-quality-reports` (530 KB), внутри `pmd.xml` содержит нарушение
  `SystemPrintln` (строка 42). Скриншот: `docs/reports/evidence/screenshots/red-run.png`.

После демонстрации дефект удалён коммитом `de4aa53`; повторный запуск ветки завершился
успешно: <https://github.com/denislinkevich11-netizen/task-manager-quality-lab/actions/runs/48869701307>
(**Success**). Скриншот: `docs/reports/evidence/screenshots/branch-green-run.png`.

---

## 8. Протокол выполнения (Приложение Б)

| Поле | Результат |
|---|---|
| ФИО / группа | Денис Линкевич / ____________________ |
| Дата / рабочая станция | 11.12.2026 / Windows 11 |
| Версия Java и вывод `java -version` | OpenJDK 21.0.13.1 (Temurin), build 21.0.13.1+2-LTS |
| Версия Maven и вывод `mvn -version` | Apache Maven 3.9.9, Java 21.0.13.1 |
| Исходная ветка / Git commit | `main`, `9a05d25` |
| Количество нарушений Checkstyle | 1 (исходно) → 0 |
| Количество замечаний PMD | 4 (исходно) → 0 |
| Количество замечаний SpotBugs | 1 (исходно) → 0 |
| Три наиболее значимых дефекта и риск | пустой `catch` (потеря причины); `==` для строк (неверная проверка); `System.out` (нет управляемого журналирования) |
| Исправления в `TaskService` / `TaskPriorityParser` | `isBlank()` + `null`, SLF4J; `Locale.ROOT`, `InvalidTaskPriorityException` с cause |
| Проверка цепочки cause | `getCause() instanceof IllegalArgumentException` — успешно |
| Количество успешных / неуспешных unit tests | 11 / 0 |
| Количество успешных / неуспешных integration tests | 5 / 0 |
| Путь к файлу журнала | `logs/task-manager.log` |
| Параметры ротации и имя архива | 10 KB, 14 периодов, 200 MB; `logs-lab/archive/task-manager.2026-12-11.N.log.gz` |
| X-Request-Id (пример) | `demo-req-400`, `demo-req-create`, `d5931f02` |
| Ссылка на GitHub Actions Run / статус | <https://github.com/denislinkevich11-netizen/task-manager-quality-lab/actions/runs/48868973859> / Success |
| Выводы по сравнению JUL и SLF4J + Logback | JUL встроен и прост, но менее гибок; SLF4J отделяет фасад от реализации, Logback даёт appenders, MDC и гибкую ротацию |
| Подпись / комментарий преподавателя | ____________________ |

---

## 9. Выводы

1. Статический анализ выявил дефекты, которые не всегда ловятся модульными тестами:
   пустой `catch`, сравнение строк через `==`, `System.out.println`, отсутствие Javadoc.
2. Исправление выполнено по первопричине, без отключения правил Checkstyle/PMD/SpotBugs.
3. Доменные исключения разделяют ошибки данных (400) и отсутствие ресурса (404);
   исходная `IllegalArgumentException` сохраняется в `getCause()`.
4. SLF4J + Logback обеспечивают уровни, параметризованные сообщения, файл, ротацию
   и корреляцию по `X-Request-Id`; MDC очищается в `finally`.
5. Quality gate локально и в GitHub Actions подтверждает, что дефектная версия
   блокируется, а исправленная — проходит все проверки.

---

## 10. Краткие ответы на контрольные вопросы

1. **Статический анализ vs тесты.** Анализ проверяет код/байт-код без выполнения
   пользовательского сценария и находит шаблоны дефектов; тесты проверяют фактическое
   поведение на данных. Они дополняют друг друга.
2. **Checkstyle, PMD, SpotBugs.** Checkstyle — стиль и соглашения по исходникам; PMD —
   шаблоны и code smells по AST; SpotBugs — потенциальные ошибки по байт-коду.
   Взаимозаменяемы не полностью, потому что анализируют разные представления и правила.
3. **Code smell.** Признак проблемы сопровождения, например длинный метод или дублирование;
   в проекте — пустой `catch` и `System.out.println` в сервисе.
4. **`==` для String.** Сравнивает ссылки, а не содержимое; для строк нужен `equals`.
   `==` уместен для примитивов, enum и проверки ссылочного равенства.
5. **SpotBugs после компиляции.** Он анализирует байт-код, поэтому классы должны быть
   скомпилированы.
6. **Checked vs unchecked.** Checked требуют обработки/объявления и подходят для
   ожидаемых внешних сбоев; unchecked — нарушения контракта и доменные ошибки.
   В работе выбраны unchecked-исключения.
7. **Пустой catch.** Подавляет ошибку, вызывающий код считает операцию успешной.
   Допустимый сценарий — осознанное восстановление с документированием, но не молчаливое
   проглатывание.
8. **Цепочка причин.** Новое исключение создаётся с `cause`, чтобы сохранить исходный
   stack trace: `new InvalidTaskPriorityException(value, cause)`.
9. **Stack trace клиенту.** Раскрывает внутренние классы, пути и конфигурацию, помогает
   атакующему; клиенту нужен безопасный код и сообщение, полная трассировка — в журнал.
10. **JUL vs SLF4J + Logback.** JUL встроен в JDK, но менее гибок; SLF4J — фасад,
    Logback — реализация с appenders, MDC и ротацией.
11. **Фасад vs реализация.** SLF4J задаёт API (`Logger`, `LoggerFactory`), Logback
    принимает события и определяет формат, уровни и назначение вывода.
12. **Уровни.** TRACE — подробная трассировка; DEBUG — диагностика разработчика;
    INFO — штатные события; WARN — ожидаемые/восстановимые отклонения; ERROR — ошибка,
    мешающая завершить операцию.
13. **Appender и rolling policy.** Appender — назначение вывода; rolling policy —
    правила ротации и архивирования. Ротацию проверяют по появлению `.gz`-архивов.
14. **MDC и requestId.** MDC хранит контекст потока; requestId позволяет найти все
    записи одного HTTP-запроса.
15. **Очистка MDC.** Потоки контейнера переиспользуются; без `MDC.remove` идентификатор
    протечёт в следующий запрос.
16. **`log.warn("...", ex.getMessage())` vs `log.error("...", ex)`.** В первом случае
    передаётся только текст и теряется stack trace; во втором Throwable передаётся
    последним аргументом и трассировка сохраняется.
17. **Quality gate в CI.** Автоматически блокирует изменения, нарушающие политику качества;
    в Pull Request это не даёт дефектам попасть в основную ветку.
18. **Отчёты после неуспешной проверки.** XML/HTML Checkstyle, PMD, SpotBugs, Surefire,
    Failsafe и JaCoCo — их публикуют артефактом даже при падении job.

---

## 11. Чек-лист самопроверки

- [x] `mvn -B -ntp -Pquality-gate clean verify` завершается со статусом `BUILD SUCCESS`.
- [x] В `config/checkstyle/checkstyle.xml` и `config/pmd/ruleset.xml` правила не удалены
      и не ослаблены.
- [x] В основном коде нет пустых `catch` и вызовов `System.out.println`.
- [x] `GET /api/tasks?priority=URGENT` возвращает HTTP 400, `getCause()` не равен `null`.
- [x] В журнале есть записи с `requestId`, в каталоге ротации создан `.gz`-архив.
- [x] В GitHub Actions есть зелёный и красный прогоны, артефакт `java-quality-reports`
      загружен в обоих случаях.
- [x] Протокол выполнения заполнен (раздел 8).

---

## 12. Использованные источники

1. Методическое пособие «Статический анализ и улучшение качества Java-кода:
   исключения и логирование», 2026.
2. Пошаговая инструкция студента по подготовке и защите ЛР, 2026.
3. Maven Checkstyle Plugin — <https://maven.apache.org/plugins/maven-checkstyle-plugin/>.
4. PMD Java rules — <https://docs.pmd-code.org/latest/pmd_rules_java.html>.
5. SpotBugs Maven Plugin — <https://github.com/spotbugs/spotbugs-maven-plugin>.
6. SLF4J — <https://www.slf4j.org/manual.html>.
7. Logback — <https://logback.qos.ch/manual/>.
8. GitHub Actions — <https://docs.github.com/actions>.
