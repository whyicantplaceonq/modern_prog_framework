# Лабораторна робота № 5. Spring MVC

Каталог книг і відгуків на Spring Boot 3.3.4. Клієнт отримує JSON від REST-контролерів. У цій версії сервлети та JSP попередньої роботи замінено анотованими методами Spring MVC.

## Запуск

Потрібні JDK 17 або новіший і Maven 3.9.x. У каталозі лабораторної виконайте:

```powershell
mvn clean package
java -jar web/target/web-5.0.0-SNAPSHOT.jar
```

Відкрийте <http://localhost:8080/books> або <http://localhost:8080/books/2>. Для зупинки натисніть `Ctrl+C`. Щоб повторити лише автоматичні перевірки, виконайте `mvn test`.

Для локальної копії Maven у папці курсу:

```powershell
$maven = (Resolve-Path '..\..\.tools\apache-maven-3.9.16\bin\mvn.cmd').Path
$cache = (Resolve-Path '..\..\.tools\repository').Path
& $maven "-Dmaven.repo.local=$cache" clean package
java -jar web/target/web-5.0.0-SNAPSHOT.jar
```

Параметри у `web/src/main/resources/application.properties`: `server.port=8080`, `catalog.page-size=10`, `catalog.db.url=jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`. Файл `data/guest.mv.db` створюється відносно робочого каталогу JVM. Для незалежного запуску з іншою БД:

```powershell
java -jar web/target/web-5.0.0-SNAPSHOT.jar --server.port=8081 --catalog.page-size=2 "--catalog.db.url=jdbc:h2:file:./data/check"
```

## Як MVC обробляє запит

1. Spring Boot реєструє `DispatcherServlet` за шляхом `/`. `WebConfig` має `@Configuration` і `@EnableWebMvc` та реалізує `WebMvcConfigurer`.
2. Spring знаходить `BooksController` або `CommentsController` за HTTP-методом і шляхом. `@PathVariable` передає ідентифікатор, `@RequestParam` — параметри вибірки, `@RequestBody` — JSON як об’єкт запиту.
3. Контролер через конструктор отримує сервіс із `core`. Сервіс перевіряє дані й викликає порт репозиторія, реалізація з `persistence` працює через JDBC та H2. Поля `id`, `bookId` та `createdAt` зберігаються під час редагування коментаря.
4. Контролер повертає `ResponseEntity`. Jackson серіалізує його тіло в JSON. Картка книги містить об’єкт `book` і сторінку `comments` зі списком `items`. У разі помилки спрацьовує `@RestControllerAdvice`.

## Маршрути

Доступні рівнозначні адреси з префіксом `/api` і без нього.

| Метод і шлях | Дані | Відповідь |
|---|---|---|
| `GET /books` | `q`, `page`, `size`, `sort` | 200, сторінка `{items,page,size,total}` |
| `GET /books/{id}` | `page` і `size` для коментарів | 200, `{book,comments}` |
| `POST /books` | JSON: `title`, `author`, `pubYear` | 201, книга і заголовок Location |
| `GET /comments?bookId={id}` | Додаткові фільтри `author`, `since` (ISO 8601), `page`, `size` | 200, сторінка коментарів |
| `POST /comments` | JSON: `bookId`, `author`, `text` | 201, створений коментар |
| `PUT /comments/{id}?bookId={bookId}` | JSON: `author`, `text` | 200, оновлений коментар |
| `DELETE /comments/{id}?bookId={bookId}` | Видалення дозволено до спливу 24 годин | 204 із порожнім тілом |

Пошук книги охоплює назву й автора. Параметр `page` починається з 0, `size` — від 1 до 100. Сортування підтримує поля `id`, `title`, `author`, `pubYear` та напрямки `asc`, `desc`. Порожні автор чи текст коментаря відхиляються; ліміти після обрізання пробілів становлять 64 та 1000 символів відповідно.

## Відтворення CRUD у PowerShell

```powershell
$url = 'http://localhost:8080'
$created = Invoke-RestMethod "$url/comments" -Method Post -ContentType 'application/json' -Body '{"bookId":1,"author":"Reader","text":"First impression"}'
Invoke-RestMethod "$url/books/1"
$commentUrl = "$url/comments/$($created.id)?bookId=1"
Invoke-RestMethod $commentUrl -Method Put -ContentType 'application/json' -Body '{"author":"Reader","text":"Revised impression"}'
Invoke-RestMethod $commentUrl -Method Delete
```

Помилки мають JSON-формат `{"error":{"status":404,"message":"Book not found"}}`. Для помилок введення повертається 400, відсутнього запису — 404, забороненого HTTP-методу — 405, простроченого видалення — 409, непідтримуваного медіатипу — 415, збою БД — 500.

[Підсумок фактичних перевірок](test-results/summary.md) · [Код у репозиторії курсу](https://github.com/whyicantplaceonq/modern_prog_framework/tree/main/lab/LAB_5_voshchenko_denis_in.62m)
