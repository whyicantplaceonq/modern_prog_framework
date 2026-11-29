package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JavalinHttpTest {
    @TempDir static Path temporary;
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static Javalin app;
    private static String originalUrl;
    private static URI base;

    @BeforeAll
    static void start() {
        originalUrl = System.getProperty("catalog.db.url");
        System.setProperty("catalog.db.url", "jdbc:h2:file:" + temporary.resolve("http"));
        app = JavalinBookApp.create().start("127.0.0.1", 0);
        base = URI.create("http://127.0.0.1:" + app.port());
    }

    @AfterAll
    static void stop() {
        try {
            if (app != null) app.stop();
        } finally {
            if (originalUrl == null) System.clearProperty("catalog.db.url");
            else System.setProperty("catalog.db.url", originalUrl);
        }
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        var request = HttpRequest.newBuilder(base.resolve(path)).method(method, body == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (body != null) request.header("Content-Type", "application/json");
        return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void readsPathAndQueryParameters() throws Exception {
        var page = send("GET", "/api/books?page=1&size=1&sort=id,asc", null);
        assertEquals(200, page.statusCode());
        assertTrue(page.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        JsonNode book = JSON.readTree(page.body()).get("items").get(0);
        assertEquals(2, book.get("id").asLong());
        assertEquals("Лісова пісня", book.get("title").asText());
        var detail = send("GET", "/api/books/2", null);
        assertEquals(200, detail.statusCode());
        assertEquals(book, JSON.readTree(detail.body()));
    }

    @Test
    void writesReadsAndDeletesCommentAsJson() throws Exception {
        var add = send("POST", "/api/comments", """
                {"bookId":1,"author":"Читач","text":"Український відгук"}
                """);
        assertEquals(201, add.statusCode());
        JsonNode comment = JSON.readTree(add.body());
        assertEquals("Український відгук", comment.get("text").asText());
        var list = send("GET", "/api/comments?bookId=1", null);
        assertEquals(200, list.statusCode());
        assertEquals(comment, JSON.readTree(list.body()).get("items").get(0));
        String path = "/api/comments/" + comment.get("id").asLong() + "?bookId=1";
        var removed = send("DELETE", path, null);
        assertEquals(204, removed.statusCode());
        assertEquals("", removed.body());
        assertEquals(404, send("DELETE", path, null).statusCode());
    }

    @Test
    void errorsUseJsonWithClientStatus() throws Exception {
        for (var response : java.util.List.of(
                send("GET", "/api/books?page=no", null),
                send("POST", "/api/comments", "{"))) {
            assertEquals(400, response.statusCode());
            assertTrue(JSON.readTree(response.body()).has("error"));
        }
        var missing = send("GET", "/api/books/999999", null);
        assertEquals(404, missing.statusCode());
        assertTrue(JSON.readTree(missing.body()).has("error"));
    }
}
