# Лабораторна №11 — підсумок перевірок

Дата перевірки: 2026-12-15. Середовище: Windows 11, JDK 21 (ціль компіляції 17), Maven 3.9.16 з `.tools`, Docker Desktop 29.10, PostgreSQL 18.7 (`postgres:18-alpine`).

## Реалізовані вимоги

* Конфігурація через змінні середовища: `SPRING_DATASOURCE_*`, `PORT`, `APP_BASE_URL`, `RESEND_API_KEY`, `MAIL_FROM`, `APP_MAIL_ADMIN`.
* PostgreSQL + Flyway (`classpath:db/migration`), `ddl-auto=validate`; міграції V1–V4 сумісні з PostgreSQL і H2.
* Mail-fix: `MailService implements MailPort` надсилає листи через HTTP API Resend; SMTP та профіль Gmail прибрано; шаблон `verify.ftl`.
* Spring Boot Actuator (`health`, `info`, `metrics`), `health` без деталей. `info` і `metrics` закрито роллю ADMIN.
* Багатоетапний `Dockerfile`, `.dockerignore`, `compose.yaml`.
* Workflow GitHub Actions `.github/workflows/lab11-deploy.yml` (PostgreSQL 18 у сервісі, `mvn clean package`, артефакт `web-jar` із JAR веб-модуля, просування `predeploy` → `deploy`).
* README із командами, змінними середовища та покроковим розгортанням на Render; `render.env.example`.

## Пройдені перевірки

| Перевірка | Результат |
|---|---|
| `mvn -B clean package` із `SPRING_DATASOURCE_*` на PostgreSQL 18 | пройдено: 40 тестів (core 7, persistence 2, web 31), 0 помилок |
| `mvn -B clean package` без цих змінних (H2) | пройдено: 37 виконано, 3 `PostgresMigrationTest` пропущено |
| `PostgresMigrationTest`: 4 успішні записи в `flyway_schema_history`, 4 початкові книги, `validate`, health UP | пройдено |
| `MailServiceTest` (7): URL, Bearer, JSON, 403, мережева помилка, немає ключа, немає адресата, небезпечна адреса API | пройдено |
| `ActuatorHealthTest` (4): публічний health без деталей, metrics для анонімного → /login, USER → 403, ADMIN → 200 | пройдено |
| `AccountLifecycleTest`, `BookCreationServiceTest`, `EmailTemplateProcessorTest` (вкл. `verify.ftl`), `CommentDeleteExceptionTest`, `JpaCatalogTest` | пройдено |
| `docker build -t mpf-lab11:local .` | пройдено, образ 374 МБ |
| Контейнер із `PORT=10000`, порожня БД PostgreSQL 18 | пройдено: Flyway застосував 4 міграції, `/actuator/health` → `{"status":"UP"}`, процес працює від `app` (не root) |
| Запуск JAR на PostgreSQL + `resend_smoke.py` (локальний приймач контракту Resend) | пройдено 7/7: 2 листи про книги (1999 / 2000), порожня назва → 400 без листа, 403 від провайдера → книга збережена, `X-Notification-Status: failed`, реєстрація відхилена при збої, лист підтвердження → активація акаунта → вхід |

## Невиконані (потрібні дії людини)

* Створення БД і Web Service на Render, змінних середовища, перевірка `/actuator/health` на `onrender.com`.
* Створення ключа Resend та реальна доставка листа (перевірено лише на локальному приймачі).
* Створення віддалених гілок `predeploy` / `deploy` і перший запуск workflow у GitHub Actions (синтаксис YAML не перевірявся запуском).
* Скріншоти Render, Resend і GitHub Actions у звіті позначено заповнювачами.

## Знімки (`screenshots/`)

`01-catalog-postgres.png`, `02-actuator-health.png`, `03-actuator-metrics.png`, `04-maven-tests.png`, `05-docker-build.png`, `06-flyway-history.png`, `07-resend-smoke.png`, `08-verification-email.png`. Знімки 04–07 — відтворені фрагменти фактичних журналів, не знімки термінала.

## Звіт

`zvit/LAB_11_voshchenko_denis_in.62m.docx` (зберігається локально, до репозиторію не входить).

## Зауваги

* Пароль `LAB_ADMIN_PASSWORD` для перевірок згенеровано випадково й не збережено в проєкті; тестові облікові дані (`admin@example.test`) існують лише в тимчасових базах.
* Flyway 10.10 показує застереження, що PostgreSQL 18 новіша за протестовані версії; міграції при цьому виконуються успішно.
