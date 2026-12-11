# Лабораторная работа: качество Java-кода, исключения и логирование

Проект основан на учебном Task Manager из предыдущей лабораторной работы: Java 21, Spring Boot 3.5.16, Maven, REST API `/api/tasks`, модель `Task`, приоритеты `LOW/NORMAL/HIGH`, JUnit 5 и интеграционные тесты.

## Состав комплекта

- `01-student-starter/` — рабочая учебная копия с заранее внесёнными дефектами. Она предназначена для первичного анализа и исправления.
- `02-teacher-solution/` — эталонная версия после исправления. В ней настроены PMD, Checkstyle, SpotBugs, SLF4J + Logback, обработка исключений и GitHub Actions quality gate.
- `Лабораторная_работа_Качество_Java_Исключения_Логирование.docx` — подробное пособие для преподавателя и студентов.

## Требования

- Windows 10/11;
- JDK 21 (проверка: `java -version`);
- Apache Maven 3.8.9+ (в исходной учебной среде использовался Maven 3.10.0; проверка: `mvn -version`);
- Git — для этапа CI; учётная запись GitHub — для удалённого запуска Workflow.

## Начать работу студенту

1. Скопируйте папку `01-student-starter` в отдельный рабочий каталог, например `G:\Idea_Work\IPPRPO_01\task-manager-quality-lab`.
2. Откройте PowerShell в корне скопированного проекта.
3. Выполните `mvn -B -ntp clean test` и зафиксируйте поведение тестов до исправления.
4. Получите отчёты статического анализа:

```powershell
mvn -B -ntp -DskipTests clean compile checkstyle:checkstyle pmd:pmd spotbugs:spotbugs
```

5. Изучите результаты в `target/`: `checkstyle-result.xml`, `pmd.xml`, `spotbugsXml.xml`, а также HTML-отчёты `reports/checkstyle.html` и `reports/pmd.html`. Цель `compile` обязательна: SpotBugs анализирует скомпилированный байт-код.
6. Исправьте дефекты и реализуйте требования пособия.
7. Запустите строгую проверку:

```powershell
mvn -B -ntp -Pquality-gate clean verify
```

## Проверка эталонного решения

Выполните команды из каталога `02-teacher-solution`:

```powershell
mvn -B -ntp clean verify
mvn -B -ntp -Pquality-gate clean verify
```

После успешной сборки:
- JAR: `target\task-manager-quality-lab-1.0.0.jar`;
- Surefire: `target\surefire-reports\`;
- Failsafe: `target\failsafe-reports\`;
- JaCoCo: `target\site\jacoco\index.html`.

## Запуск приложения

```powershell
mvn spring-boot:run
```

Проверка:

```powershell
Invoke-RestMethod -Uri 'http://localhost:8080/api/tasks'
$json = '{"title":"Проверка качества","description":"Пробный запрос","priority":"HIGH"}'
$created = Invoke-RestMethod -Method Post `
  -Uri 'http://localhost:8080/api/tasks' `
  -ContentType 'application/json; charset=utf-8' `
  -Body ([Text.Encoding]::UTF8.GetBytes($json))
$created
Invoke-RestMethod -Uri 'http://localhost:8080/api/tasks?priority=HIGH'
```

Неправильный приоритет должен возвращать HTTP 400, а неизвестный идентификатор задачи — HTTP 404. При первом запуске рабочие задачи хранятся в памяти и очищаются при перезапуске приложения.

## Логи

Основной Logback-конфиг: `src/main/resources/logback-spring.xml`. Текущий журнал: `logs/task-manager.log`, архивы: `logs/archive/`. Настройки можно переопределить переменными окружения `LOG_DIR`, `APP_LOG_LEVEL`, `LOG_MAX_FILE_SIZE`.

Пример теста ротации в PowerShell (перед стартом приложения):

```powershell
$env:LOG_DIR = 'logs-lab'
$env:LOG_MAX_FILE_SIZE = '10KB'
$env:APP_LOG_LEVEL = 'DEBUG'
mvn spring-boot:run
```

В другом окне PowerShell создайте серию запросов POST (см. пособие), затем проверьте `logs-lab\archive`. После демонстрации удалите переменные окружения командой `Remove-Item Env:LOG_DIR, Env:LOG_MAX_FILE_SIZE, Env:APP_LOG_LEVEL -ErrorAction SilentlyContinue`.

Для сравнения JUL запустите после компиляции:

```powershell
java -cp target\classes by.edu.example.taskmanager.logging.JulLoggingDemo
```

## CI

В эталонном проекте находится `.github/workflows/quality.yml`. После публикации проекта в GitHub Workflow выполняется на `windows-latest`, устанавливает Temurin JDK 21 и запускает `mvn -B -ntp -Pquality-gate clean verify`. При нарушениях quality gate Job получает статус failure; диагностические отчёты загружаются даже при ошибке.

## Важное замечание о проверке

Проект и инструкции подготовлены под Maven и JDK 21. В среде подготовки комплекта Maven не был установлен, поэтому здесь не выполнялся фактический `mvn clean verify`; перед раздачей группе преподавателю следует выполнить обе Maven-команды в своей Windows-среде и сверить фактические версии плагинов с локальным Maven Central.
