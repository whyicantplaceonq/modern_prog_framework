# Лабораторна робота № 3. REST-каталог на Javalin

Застосунок для пошуку книг, перегляду коментарів, додавання записів та видалення свіжих коментарів. Він використовує незмінені модулі `core` і `persistence` лабораторної №2. HTTP-рівень працює на Javalin 6.2.0 та вбудованому Jetty. Окрема версія роботи зберігається у гілці `lab3-javalin`.

## Запуск

Потрібні JDK 17 або новіший і Maven 3.9.x. У каталозі цієї лабораторної виконайте:

```powershell
mvn clean install
mvn -f web/pom.xml exec:java
```

Сторінка каталогу — <http://localhost:8080/>. JSON API — <http://localhost:8080/api/books>. Для зупинки натисніть `Ctrl+C`. Якщо порт зайнятий, виконайте `mvn -f web/pom.xml "-Dapp.port=8081" exec:java`. Перший запуск завантажує залежності Maven. `mvn test` повторює тести усіх модулів.

Для Maven із папки курсу:

```powershell
$maven = (Resolve-Path '..\..\.tools\apache-maven-3.9.16\bin\mvn.cmd').Path
$cache = (Resolve-Path '..\..\.tools\repository').Path
& $maven "-Dmaven.repo.local=$cache" clean install
& $maven "-Dmaven.repo.local=$cache" -f web/pom.xml exec:java
```

## Модулі й обробка запиту

| Модуль | Відповідальність |
|---|---|
| `core` | Моделі, порти, перевірка значень, правило видалення протягом перших 24 годин |
| `persistence` | JDBC, схема H2, зберігання та фільтрація даних |
| `web` | Точка входу `sumdu.edu.ua.web.JavalinBookApp`, маршрути, статична сторінка, журнал запитів та HTTP-помилки |

Застосунок запускається як звичайний Java-клас через exec-maven-plugin 3.5.0. `app.before()` записує метод і шлях запиту. Обробник звертається до сервісу через `Context`: зчитує query- і path-параметри або JSON, обирає статус і повертає результат. `app.exception()` перетворює винятки на HTTP-відповіді.

Файлова H2 створюється автоматично за адресою `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`. Розташування `data/guest.mv.db` визначає робочий каталог JVM. Для окремого тестового сховища використовуйте аргумент Maven `-Dcatalog.db.url=jdbc:h2:file:./data/verification`. Розпочніть з окремої папки цієї роботи, щоб кожна лабораторна мала власну БД. Статичний HTML-клієнт отримує каталог через `fetch()`.

## REST-маршрути

| Запит | Результат |
|---|---|
| `GET /api/books?q=...&page=0&size=10&sort=title,asc` | JSON-сторінка, пошук за назвою та автором. Підтримуються поля сортування id, title, author, pubYear. |
| `GET /api/books/{id}` | Книга за ID |
| `POST /api/books` | JSON із полями title, author, pubYear; створена книга й статус 201 |
| `GET /api/comments?bookId=1` | Сторінка коментарів; параметри author, since (UTC ISO 8601), page та size |
| `POST /api/comments` | JSON із полями bookId, author, text; створений коментар й статус 201 |
| `DELETE /api/comments/{id}?bookId=1` | Видалення свіжого коментаря, статус 204 із порожнім тілом |

Нумерація сторінок починається з нуля, розмір — від 1 до 100. Назва й автор книги обов’язкові; рік має бути додатним. Для коментарів обов’язкові автор до 64 символів та текст до 1000 символів. Помилки запиту повертають 400, відсутній запис — 404, видалення після завершення 24 годин — 409, внутрішня помилка — 500.

Відкрийте [приклади запитів у форматі REST Client](requests.http). Виконайте іменований запит `addComment` перед видаленням: клієнт підставить повернений сервером ID.

## Servlet API та Javalin

| Дія | Лабораторна №2 · Servlet API | Лабораторна №3 · Javalin |
|---|---|---|
| Визначити маршрут | URL у web.xml та обробка HTTP-методу в сервлеті | `app.get()`, `app.post()`, `app.delete()` |
| Прочитати параметри | `request.getParameter()`, розбір `getPathInfo()` | `ctx.queryParam()`, `ctx.pathParam()` |
| Прочитати JSON | ObjectMapper читає потік запиту | `ctx.bodyAsClass()` |
| Повернути відповідь | `response.setStatus()`, запис у потік | `ctx.status()`, `ctx.json()` |
| Загальна обробка | Servlet Filter | `app.before()`, `app.exception()` |

[Код роботи в репозиторії курсу](https://github.com/whyicantplaceonq/modern_prog_framework/tree/lab3-javalin/lab/LAB_3-javalin_voshchenko_denis_in.62m)
