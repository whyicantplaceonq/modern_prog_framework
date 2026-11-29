# Лабораторна робота № 6. Thymeleaf у Spring MVC

Серверний каталог книжок із формою додавання та відгуками. Інтерфейс перекладено українською, англійською і французькою. Модулі `core` та `persistence` взято з лабораторної №5: у них залишилися правила предметної області, JDBC-репозиторії та файл схеми H2.

## Запуск

У каталозі лабораторної виконайте під JDK 17 або новішим і Maven 3.9.x:

```powershell
mvn clean package
java -jar web/target/web-6.0.0-SNAPSHOT.jar
```

Відкрийте [каталог](http://localhost:8080/books) або [форму додавання книги](http://localhost:8080/books/add). Для зупинки сервера натисніть `Ctrl+C`. Окремий запуск тестів — `mvn test`.

Команди для встановленої в папці курсу копії Maven:

```powershell
$maven = (Resolve-Path '..\..\.tools\apache-maven-3.9.16\bin\mvn.cmd').Path
$cache = (Resolve-Path '..\..\.tools\repository').Path
& $maven "-Dmaven.repo.local=$cache" clean package
java -jar web/target/web-6.0.0-SNAPSHOT.jar
```

Базовий URL H2 — `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`. Файл `data/guest.mv.db` створюється відносно поточного каталогу JVM. Щоб ізолювати тестові дані та запустити іншу копію:

```powershell
java -jar web/target/web-6.0.0-SNAPSHOT.jar --server.port=8081 --catalog.page-size=2 "--catalog.db.url=jdbc:h2:file:./data/check"
```

## Сторінки та форми

| Адреса | Призначення |
|---|---|
| `GET /books` | Список, пошук за назвою чи автором (`q`), сторінки (`page`, `size`) та умовне повідомлення для порожньої вибірки |
| `GET /books/add`, `GET /books/new` | Дві адреси однієї форми додавання книги |
| `POST /books` | Зберігає поля title, author, pubYear. Успіх перенаправляє до каталогу |
| `GET /comments?bookId={id}` | Книжка та її відгуки |
| `POST /comments` | Додає відгук за полями bookId, author і text |
| `POST /comments/delete` | Видаляє відгук за bookId та commentId протягом перших 24 годин |

Після успішного POST браузер виконує GET за адресою з `Location`. Повторне завантаження цієї сторінки не дублює запис. Некоректна форма повертає HTML зі статусом 400 та дозволяє виправити введені дані. Клієнти попередньої роботи можуть використовувати JSON за адресами `/api/books` та `/api/comments`.

## Як створюється HTML

`BooksController` передає колекцію та параметри сторінки в `Model` і повертає ім’я представлення. Автоконфігурація `spring-boot-starter-thymeleaf` знаходить шаблон у `web/src/main/resources/templates/`. Перегляд `books.html` обходить книги з `th:each` і показує умовний елемент за відсутності результатів. Тексти з бази виводяться через `th:text` з HTML-екрануванням.

`book-form.html` та адреса зі зразка PDF `/books/new` використовують спільну розмітку форми. `th:object` і `th:field` пов’язують поля із вхідною моделлю `BookForm`. Вона містить тільки введені користувачем значення; ідентифікатор доменного `Book` генерує база. Результат прив’язування даних доступний через `BindingResult`. `CommentsController` формує модель для `book-comments.html`. Спільна навігація з перемикачем мов розташована у `fragments/header.html` та вставляється через `th:replace`.

## Перевірка локалізації

Українські повідомлення містяться в `messages.properties`, англійські — у `messages_en.properties`, французькі — у `messages_fr.properties`. Файли мають кодування UTF-8. Без явного вибору використовується підтримувана мова браузера, а без відповідної мови — українська. Параметр `lang` змінює мову і зберігає вибір у cookie `lang` на 30 днів. Cookie має перевагу над заголовком браузера.

```powershell
curl.exe -s -H "Accept-Language: en" "http://localhost:8080/books"
curl.exe -s -H "Accept-Language: fr" "http://localhost:8080/books?q=no-match"
```

У браузері відкрийте `/books?lang=fr`, а потім перейдіть до форми — її написи також мають бути французькою. Для повернення до української відкрийте `/books?lang=uk`.

[Код лабораторної в GitHub](https://github.com/whyicantplaceonq/modern_prog_framework/tree/main/lab/LAB_6_voshchenko_denis_in.62m)
