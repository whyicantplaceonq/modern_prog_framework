# Лабораторна робота № 4. Spring Core & Boot

Каталог книжок із відгуками демонструє інверсію керування (IoC), ін’єкцію залежностей (DI) та автоконфігурацію Spring Boot 3.3.4. Основа — трирівневий проєкт лабораторної №2: бізнес-правила зосереджені у core, доступ до H2 — у persistence, HTTP та JSP — у web.

## Збірка та запуск

Потрібні JDK 17 або новіший і Maven 3.9.x. Виконайте з каталогу цієї роботи:

```powershell
mvn clean package
java -jar web/target/web-4.0.0-SNAPSHOT.war
```

У браузері відкрийте <http://localhost:8080/books> або <http://localhost:8080/books/1>. Для зупинки натисніть `Ctrl+C`. Команда `mvn test` запускає перевірки всіх модулів. Для локальної копії Maven у папці курсу:

```powershell
$maven = (Resolve-Path '..\..\.tools\apache-maven-3.9.16\bin\mvn.cmd').Path
$cache = (Resolve-Path '..\..\.tools\repository').Path
& $maven "-Dmaven.repo.local=$cache" clean package
java -jar web/target/web-4.0.0-SNAPSHOT.war
```

Кореневий POM успадковує `spring-boot-starter-parent:3.3.4`. Модуль web підключає `spring-boot-starter-web`, вбудований Tomcat, Jasper та JSTL. Maven пакує застосунок у виконуваний WAR із точкою входу `sumdu.edu.ua.web.AppInit`. Окрема версія `4.0.0-SNAPSHOT` відрізняє артефакти цієї роботи від попередніх.

## Як взаємодіють біни

1. `SpringApplication.run()` створює контекст. `@SpringBootApplication(scanBasePackages = "sumdu.edu.ua")` охоплює пакети всіх трьох модулів.
2. Компонент `Db` отримує JDBC URL із конфігурації. Під час `@PostConstruct` він виконує `schema.sql`, який створює таблиці та додає початкові книги. Репозиторії `JdbcBookRepository` і `JdbcCommentRepository` позначено `@Repository`.
3. Spring передає порти репозиторіїв у конструктори сервісів `@Service`. `CommentService` також отримує `CatalogService` і власний бін `Clock`, створений у методі `ServletConfig.clock()` з анотацією `@Bean`. Годинник UTC використовується під час створення та перевірки віку коментаря.
4. `@Configuration ServletConfig` реєструє `BooksServlet`, `BooksApiServlet` і `CommentsServlet` через `ServletRegistrationBean`. Сервлети отримують сервіси через конструктори. `FilterRegistrationBean` підключає фільтр помилок.
5. Після `ApplicationReadyEvent` компонент `StartupDiagnostics` звертається до каталогу через поле `@Autowired` й отримує часову зону з ін’єктованого годинника. Запис `Catalog ready: books=..., zone=Z` у журналі підтверджує реальну взаємодію бінів і БД.

Spring Boot за залежностями у classpath налаштовує вбудований сервер. Параметр `spring.autoconfigure.exclude` вимикає `WebMvcAutoConfiguration`: HTML рендерять JSP у `WEB-INF/views/` через сервлети, зареєстровані у Java-конфігурації. Файл `web.xml` для цих маршрутів не потрібен.

## Зовнішні налаштування

Файл — `web/src/main/resources/application.properties`.

| Параметр | Значення за замовчуванням | Призначення |
|---|---|---|
| `spring.application.name` | `book-catalog` | Назва застосунку |
| `server.port` | `8080` | Порт вбудованого Tomcat |
| `spring.main.web-application-type` | `servlet` | Тип вебзастосунку |
| `catalog.page-size` | `10` | Розмір сторінки каталогу й коментарів без явного параметра size; допустимо від 1 до 100 |
| `catalog.db.url` | `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE` | Файлова БД, шлях відносно поточного каталогу JVM |

Щоб запустити той самий WAR на іншому порту з іншим розміром сторінки та окремою базою:

```powershell
java -jar web/target/web-4.0.0-SNAPSHOT.war --server.port=8081 --catalog.page-size=2 "--catalog.db.url=jdbc:h2:file:./data/check"
```

## Перевірка з браузера й термінала

| Метод і шлях | Результат |
|---|---|
| `GET /books`, `GET /books/{id}` | JSP-каталог із пошуком та пагінацією, картка книжки та відгуки |
| `GET /comments?bookId={id}`, `POST /comments` | Сторінка відгуків і надсилання HTML-форми |
| `GET /api/books`, `GET /api/books/{id}` | Сторінка у JSON або одна книга |
| `POST /api/books` | JSON із полями title, author, pubYear; статус 201 |
| `GET /api/comments?bookId={id}` | Коментарі вибраної книги |
| `POST /api/comments` | Створення коментаря з полями bookId, author, text; статус 201 |
| `DELETE /api/comments/{id}?bookId={bookId}` | Видалення протягом перших 24 годин; статус 204 |

```powershell
Invoke-RestMethod 'http://localhost:8080/api/books?page=0&size=2&sort=title,asc'
$comment = Invoke-RestMethod 'http://localhost:8080/api/comments' -Method Post -Body @{bookId=1; author='Reader'; text='Hello'}
Invoke-RestMethod "http://localhost:8080/api/comments/$($comment.id)?bookId=1" -Method Delete
```

Тести перевіряють реєстрацію бінів і маршрутів у контексті, вплив конфігурації на HTTP, взаємодію сервісу та репозиторія, правила архітектури, файлову H2 і точну межу видалення. Фактичні результати наведено у [підсумку перевірки](test-results/summary.md).

[Код лабораторної у репозиторії курсу](https://github.com/whyicantplaceonq/modern_prog_framework/tree/main/lab/LAB_4_voshchenko_denis_in.62m)
