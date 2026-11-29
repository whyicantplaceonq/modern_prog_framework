package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "catalog.db.url=jdbc:h2:mem:thymeleaf_views;DB_CLOSE_DELAY=-1"
})
class ThymeleafCatalogTest {
    @LocalServerPort int port;
    @Autowired CatalogService books;
    @Autowired CommentService comments;
    private final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();

    private HttpResponse<String> send(String path, String language, Map<String, String> data) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (language != null) req.header("Accept-Language", language);
        if (data != null) {
            String body = data.entrySet().stream()
                    .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            req.header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body));
        }
        return client.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void defaultCatalogIsRenderedOnServer() throws Exception {
        var response = send("/books", null, null);
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("text/html"));
        assertTrue(response.body().contains("Каталог книг"));
        assertTrue(response.body().contains("Кобзар"));
        assertFalse(response.body().contains("th:each"));
    }

    @Test
    void requestLanguageAndPersistentSelectionControlTranslations() throws Exception {
        assertTrue(send("/books", "en-US,en;q=0.8", null).body().contains("Books catalog"));
        assertTrue(send("/books", "fr-FR,fr;q=0.8", null).body().contains("Catalogue des livres"));
        var selected = send("/books?lang=fr", "en", null);
        assertTrue(selected.body().contains("Catalogue des livres"));
        String cookie = selected.headers().allValues("Set-Cookie").stream()
                .filter(value -> value.startsWith("lang=")).findFirst().orElseThrow();
        assertTrue(cookie.toLowerCase().contains("max-age=2592000"));
        assertTrue(send("/books/add", "en", null).body().contains("Ajouter un livre"));
        assertTrue(send("/books?lang=uk", "fr", null).body().contains("Каталог книг"));
    }

    @Test
    void bothPageAddressesExposeBoundBookForm() throws Exception {
        for (String path : new String[]{"/books/add", "/books/new"}) {
            var response = send(path, "en", null);
            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("Add book"));
            assertTrue(response.body().contains("name=\"title\""));
            assertTrue(response.body().contains("name=\"author\""));
            assertTrue(response.body().contains("name=\"pubYear\""));
        }
    }

    @Test
    void validBookFormRedirectsAndInvalidFormKeepsUserInput() throws Exception {
        String title = "Літера і <знак>";
        var valid = send("/books", "uk", Map.of("title", title, "author", "Тестовий автор", "pubYear", "2025"));
        assertEquals(302, valid.statusCode());
        assertTrue(valid.headers().firstValue("Location").orElseThrow().endsWith("/books"));
        var stored = books.list(title, 0, 10, null);
        assertEquals(1, stored.total());
        String catalog = send("/books?q=" + URLEncoder.encode(title, StandardCharsets.UTF_8), "uk", null).body();
        assertTrue(catalog.contains("&lt;знак&gt;"));

        String invalidTitle = "Рік введено помилково";
        var invalid = send("/books", "uk", Map.of("title", invalidTitle, "author", "Автор", "pubYear", "abc"));
        assertEquals(400, invalid.statusCode());
        assertTrue(invalid.body().contains(invalidTitle));
        assertEquals(0, books.list(invalidTitle, 0, 10, null).total());
    }

    @Test
    void emptySearchUsesLocalizedConditionalMessage() throws Exception {
        var empty = send("/books?q=no-match-7f39", "fr", null);
        assertEquals(200, empty.statusCode());
        assertTrue(empty.body().contains("Pas encore de livres"));
        assertFalse(empty.body().contains("Кобзар"));
    }

    @Test
    void commentFormsCreateAndDeleteWithinSelectedBook() throws Exception {
        Book book = books.add("Книга для відгуків", "Автор", 2020);
        String id = Long.toString(book.id());
        String detail = "/comments?bookId=" + id;
        var created = send("/comments", "en", Map.of("bookId", id, "author", "Reader", "text", "My view"));
        assertEquals(302, created.statusCode());
        assertTrue(created.headers().firstValue("Location").orElseThrow().endsWith(detail));
        assertTrue(send(detail, "en", null).body().contains("My view"));
        long commentId = comments.list(book.id(), "", null, 0, 10).items().get(0).id();
        var deleted = send("/comments/delete", "en", Map.of("bookId", id, "commentId", Long.toString(commentId)));
        assertEquals(302, deleted.statusCode());
        assertFalse(send(detail, "en", null).body().contains("My view"));
    }
}
