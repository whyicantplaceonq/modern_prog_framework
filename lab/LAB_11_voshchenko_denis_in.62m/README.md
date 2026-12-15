# Лабораторна робота №11. Docker, PostgreSQL та розгортання на Render

Книжковий каталог із лабораторної №10 підготовлено до хмарного запуску: конфігурація береться зі змінних середовища, база даних — PostgreSQL, застосунок збирається у Docker-образ, а листи надсилаються через HTTP API сервісу [Resend](https://resend.com/) (проєкт Mail-fix), бо на Render закриті SMTP-порти 465/587. Стан сервісу перевіряє Spring Boot Actuator.

## Що змінено порівняно з лабораторною №10

| Область | Зміна |
|---|---|
| База даних | H2 замінено на PostgreSQL; `spring.jpa.hibernate.ddl-auto=validate`, схему створює лише Flyway. Міграції `V1`–`V4` переписано на SQL, спільний для PostgreSQL і H2 (без `MERGE`, `IF NOT EXISTS` у `ADD CONSTRAINT`, `TIMESTAMP(9)`) |
| Конфігурація | `SPRING_DATASOURCE_URL/USERNAME/PASSWORD`, `PORT`, `APP_BASE_URL`, `RESEND_API_KEY`, `MAIL_FROM`, `APP_MAIL_ADMIN` мають значення за замовчуванням для локального запуску |
| Листи | SMTP (`JavaMailSender`, профіль Gmail) прибрано. `MailService` реалізує порт `MailPort` і через `RestTemplate` надсилає `POST https://api.resend.com/emails` із заголовком `Authorization: Bearer <ключ>`. Нові шаблон `verify.ftl` і лист підтвердження реєстрації |
| Actuator | Залежність `spring-boot-starter-actuator`; `health` доступний усім без деталей, `info` і `metrics` — лише ролі ADMIN |
| Контейнер | `Dockerfile` (багатоетапний, JRE 17, користувач без прав root), `.dockerignore`, `compose.yaml` |
| CI/CD | Workflow `.github/workflows/lab11-deploy.yml` у корені репозиторію: тести на PostgreSQL, збирання й збереження JAR веб-модуля як артефакту `web-jar`, потім fast-forward гілки `deploy` із `predeploy` |

## Локальний запуск

Потрібні JDK 17+, Maven 3.9 і Docker. У папці лабораторної:

```powershell
docker compose up -d db
..\..\.tools\apache-maven-3.9.16\bin\mvn.cmd -B clean package
$env:LAB_ADMIN_EMAIL = 'admin@example.test'
$env:LAB_ADMIN_PASSWORD = Read-Host 'Пароль адміністратора'
java -jar web/target/web-11.0.0-SNAPSHOT.jar
```

Застосунок: <http://localhost:8080>, перевірка стану: <http://localhost:8080/actuator/health>. Без змінних `SPRING_DATASOURCE_*` використовується база `mpf_labs` із `compose.yaml` (`mpf_user` / `mpf_pass` — лише для локальної розробки).

Тести без PostgreSQL запускаються на H2 у пам'яті (профіль `h2`), три тести `PostgresMigrationTest` пропускаються. Щоб виконати їх, задайте змінні (так працює CI):

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/mpf_labs'
$env:SPRING_DATASOURCE_USERNAME = 'mpf_user'
$env:SPRING_DATASOURCE_PASSWORD = 'mpf_pass'
mvn -B clean package
```

### Контейнер

```powershell
docker build -t mpf-lab11:local .
docker compose --profile app up --build      # база + застосунок
```

Образ збирається з `-DskipTests`, тому що тести (потрібна PostgreSQL) виконує CI. Render запускає той самий образ і передає порт у змінній `PORT`: у `application.properties` задано `server.port=${PORT:8080}`.

## Змінні середовища

| Змінна | Призначення | За замовчуванням |
|---|---|---|
| `PORT` | порт HTTP (Render) | `8080` |
| `APP_BASE_URL` | публічна адреса для посилань у листах | `http://localhost:8080` |
| `SPRING_DATASOURCE_URL` | JDBC-адреса PostgreSQL | `jdbc:postgresql://localhost:5432/mpf_labs` |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | облікові дані БД | `mpf_user` / `mpf_pass` |
| `RESEND_API_KEY` | API-ключ Resend (секрет) | порожньо — листи не надсилаються |
| `MAIL_FROM` | відправник | `Book App <onboarding@resend.dev>` |
| `APP_MAIL_ADMIN` | адресат службових листів | порожньо |
| `LAB_ADMIN_EMAIL` / `LAB_ADMIN_PASSWORD` | початковий адміністратор | не створюється |
| `RESEND_API_URL` | адреса API (для локального тестового приймача) | `https://api.resend.com/emails` |
| `LOG_SQL`, `LOG_SQL_BIND` | рівні журналу SQL і параметрів (`DEBUG`/`TRACE`) | `INFO` |

Шаблон для панелі Render — `render.env.example`. Справжні значення в репозиторій не потрапляють.

## Розсилка через Resend (Mail-fix)

`MailService` будує HTML із FreeMarker-шаблонів (`new_book.ftl`, `verify.ftl`) і надсилає JSON `{from, to, subject, html}`. Якщо ключ не задано, адресата немає або Resend відповів не 2xx, кидається `MailDeliveryException`:

* реєстрація відкочується в транзакції (користувач не лишається без листа підтвердження);
* додавання книги зберігається, а відповідь містить `X-Notification-Status: failed` (для форми — повідомлення на сторінці).

Тестовий відправник `onboarding@resend.dev` дозволяє слати лише на власну пошту, з якою зареєстровано Resend. Тому `APP_MAIL_ADMIN` і адреса реєстрації мають збігатися з нею, інакше Resend поверне 403 (це ж відображено в журналі). Для довільних адресатів потрібен власний підтверджений домен.

Локальна перевірка без реальної доставки: `web/src/test/python/resend_smoke.py` піднімає приймач із контрактом Resend, а застосунок запускається з `RESEND_API_URL=http://127.0.0.1:18025/emails`:

```powershell
$env:RESEND_API_KEY = 're_local_test_key'; $env:RESEND_API_URL = 'http://127.0.0.1:18025/emails'
$env:APP_MAIL_ADMIN = 'owner@example.test'; $env:APP_BASE_URL = 'http://127.0.0.1:8080'
java -jar web/target/web-11.0.0-SNAPSHOT.jar          # в іншому вікні:
python web/src/test/python/resend_smoke.py --dump-dir mails
```

Сценарій перевіряє два листи про книги (до й після 2000 року), відмову на порожню назву, відповідь 403 від провайдера, відкат реєстрації, лист підтвердження та вхід після переходу за посиланням.

## Розгортання на Render

Дії в облікових записах GitHub, Render і Resend виконує людина, застосунок лише готовий до них:

1. **Resend.** Створіть ключ API (Sending access) і збережіть його — показується один раз.
2. **Гілки.** Створіть `predeploy` і `deploy`: `git push origin main:predeploy`, `git push origin main:deploy`. Далі робочі зміни надсилайте в `predeploy`; workflow виконає тести на PostgreSQL 18 і зсуне `deploy`.
3. **PostgreSQL.** На Render: New → Postgres (регіон той самий, що й у сервісу). Скопіюйте **Internal Database URL**.
4. **JDBC-адреса.** З `postgresql://USER:PASSWORD@HOST/DATABASE` приберіть `USER:PASSWORD@`, замініть префікс на `jdbc:postgresql://` і додайте порт: `jdbc:postgresql://HOST:5432/DATABASE`. Логін і пароль задайте окремими змінними.
5. **Web Service.** New → Web Service, репозиторій із цим проєктом, гілка `deploy`, Language = Docker, **Root Directory** = `lab/LAB_11_voshchenko_denis_in.62m` (Dockerfile лежить у цій папці). Health Check Path = `/actuator/health`.
6. **Змінні середовища** з `render.env.example`: `APP_BASE_URL` (адреса `https://<назва>.onrender.com`), `SPRING_DATASOURCE_*`, `RESEND_API_KEY`, `APP_MAIL_ADMIN`, `LAB_ADMIN_EMAIL`, `LAB_ADMIN_PASSWORD`.
7. Після деплою відкрийте `https://<назва>.onrender.com/actuator/health` — очікується `{"status":"UP"}`. Метрики (`/actuator/metrics/http.server.requests`) доступні після входу адміністратора. У журналі Render має бути рядок `Successfully applied 4 migrations`.

Безкоштовний екземпляр Render засинає після простою, перший запит після цього повільний.

## Рішення щодо безпеки

* Секрети беруться лише із середовища; значення за замовчуванням — тільки для локального запуску.
* `/actuator/health` без деталей публічний, решта `/actuator/**` вимагає ролі ADMIN (у методичці метрики відкриті всім).
* Журнал SQL та значень параметрів вимкнено за замовчуванням: у параметрах трапляються e-mail та хеші паролів. Для налагодження змініть `LOG_SQL` і `LOG_SQL_BIND`.
* Адреса провайдера пошти має бути HTTPS (або loopback HTTP для тестового приймача), ключ не потрапляє в журнал.
* Контейнер працює від користувача без прав root.
* Явний `hibernate.dialect` із методички прибрано: Hibernate 6 визначає PostgreSQL сам, а явне значення дає застереження про застарілість.

## Структура

* `core` — домен, порти (`MailPort` та інші), сервіси, виключення;
* `persistence` — JPA, адаптери, міграції Flyway (PostgreSQL JDBC і `flyway-database-postgresql`);
* `web` — контролери, Thymeleaf-сторінки, безпека, `MailService`, Actuator.

[Код лабораторної у репозиторії](https://github.com/whyicantplaceonq/modern_prog_framework/tree/main/lab/LAB_11_voshchenko_denis_in.62m)
