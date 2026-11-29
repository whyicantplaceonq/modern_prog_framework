# Лабораторна робота № 2. Трирівнева архітектура

Каталог книжок із пошуком, пагінацією й відгуками. З каталогу можна відкрити сторінку книги, додати коментар та видалити його протягом перших 24 годин.

## Збірка і запуск

Потрібні JDK 17 або новіший та Maven 3.9.x. Збирання перевірено під JDK 21 із рівнем сумісності Java 17. У каталозі цієї лабораторної виконайте:

```powershell
mvn clean install
mvn -f web/pom.xml jetty:run
```

Відкрийте <http://localhost:8080/books>. Для зупинки натисніть `Ctrl+C`. Перша команда запускає тести всіх модулів та встановлює артефакти у локальний репозиторій Maven. Друга запускає web-модуль через Jetty 11.0.20. Архів вебзастосунку — `web/target/web-1.0.0-SNAPSHOT.war`. Окремий запуск тестів — `mvn test`.

Якщо використовуєте Maven із папки курсу, замініть `mvn` на команду нижче та додайте аргументи відповідної операції після неї:

```powershell
$maven = (Resolve-Path '..\..\.tools\apache-maven-3.9.16\bin\mvn.cmd').Path
$cache = (Resolve-Path '..\..\.tools\repository').Path
& $maven "-Dmaven.repo.local=$cache" clean install
& $maven "-Dmaven.repo.local=$cache" -f web/pom.xml jetty:run
```

Порт можна вибрати через `-Djetty.http.port=8081`. Стандартний URL бази — `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`. Шлях відносний до робочого каталогу JVM. Для ізольованого запуску передайте інший JDBC URL у `-Dcatalog.db.url=...`. База H2 2.2.224 ініціалізується зі `schema.sql`. Початковий каталог містить чотири книги. Повторний запуск зберігає додані книги й коментарі.

## Модулі

| Модуль | Відповідальність |
|---|---|
| `core` (JAR) | Моделі Book і Comment, сторінки результатів, порти сховища, валідація та правило видалення |
| `persistence` (JAR) | JDBC-реалізації портів, схема H2, параметризовані запити та вибірка даних для сторінок |
| `web` (WAR) | HTML, JSON API, Jakarta Servlet 5, обробка помилок, журнал SLF4J/Logback |

Під час запуску `Beans` знаходить реалізацію інтерфейсу `RepositoryProvider` через Java ServiceLoader. Реалізація зареєстрована у `persistence/src/main/resources/META-INF/services`. Web компілюється проти портів core, а JAR persistence включений у WAR як залежність зі scope `runtime`.

`CommentService.delete` читає дату створення зі сховища за парою `bookId` і `commentId`. Поки `createdAt ≤ now < createdAt + 24h`, видалення дозволене. Рівно через 24 години сервіс повертає конфлікт. Ін’єкція `Clock` дає змогу перевірити обидві сторони межі з точністю до наносекунди. Вік коментаря не надходить від клієнта.

## Маршрути і перевірка

| Метод і шлях | Результат |
|---|---|
| `GET /books` | HTML-каталог; параметри `q`, `page`, `size`, `sort` |
| `GET /books/{id}`, `GET /comments?bookId={id}` | HTML-сторінка книги з коментарями й формою |
| `GET /api/books`, `GET /api/books/{id}` | JSON-сторінка каталогу або окрема книга |
| `POST /api/books` | Поля JSON `title`, `author`, `pubYear`; відповідь 201 із книгою |
| `GET /api/comments?bookId={id}` | JSON-сторінка коментарів; підтримує `author`, `since` (UTC/ISO 8601), `page`, `size` |
| `POST /api/comments` | JSON або поля форми `bookId`, `author`, `text`; відповідь 201 зі створеним коментарем |
| `DELETE /api/comments/{id}?bookId={bookId}` | Видалення в межах дозволеного часу, відповідь 204 |
| `POST /comments` | Надсилання HTML-форми. Для видалення форма додає `_method=delete` і `commentId`. Після успіху — 303 на сторінку коментарів |

Нумерація сторінок починається з нуля. Розмір — від 1 до 100, типове значення 10. Пошук книг перевіряє назву й автора без урахування регістру. Приклади сортування — `title,asc`, `pubYear,desc`; допустимі поля `id`, `title`, `author`, `pubYear`. Типове сортування — `id,desc`. Число `total` відповідає активним фільтрам.

```powershell
Invoke-RestMethod 'http://localhost:8080/api/books?page=0&size=2&sort=title,asc'
$comment = Invoke-RestMethod 'http://localhost:8080/api/comments' -Method Post -Body @{bookId=1; author='Reader'; text='Hello'}
Invoke-RestMethod "http://localhost:8080/api/comments/$($comment.id)?bookId=1" -Method Delete
```

Помилки мають вигляд `{"error":{"status":404,"message":"Book not found"}}`. Код 400 означає некоректні дані, 404 — відсутній ресурс, 409 — закрите вікно видалення, 500 — внутрішній збій. Відповіді з HTML і JSON використовують UTF-8. Успішні створення й видалення коментарів фіксуються на рівні INFO, помилки запитів — WARN, внутрішні збої — ERROR.

ArchUnit перевіряє незалежність core від JDBC, Servlet API та зовнішніх модулів, незалежність persistence від web, відсутність залежності вебкласів від реалізацій JDBC та розміщення контролерів і реалізацій репозиторіїв. Інтеграційні тести JDBC створюють тимчасові файлові БД і перевіряють валідацію, сортування, фільтри, межу видалення та збереження після повторного відкриття.

[Папка лабораторної у репозиторії курсу](https://github.com/whyicantplaceonq/modern_prog_framework/tree/main/lab/LAB_2_voshchenko_denis_in.62m)
