package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "catalog.db.url=jdbc:h2:mem:catalog_mvc;DB_CLOSE_DELAY=-1", "catalog.page-size=2"
})
class CatalogMvcTest {
    @LocalServerPort int port;
    @Autowired ServletContext servletContext;
    @Autowired RequestMappingHandlerMapping mappings;
    @Autowired ObjectMapper json;
    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> send(String method, String path, String payload) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (payload == null) builder.method(method, HttpRequest.BodyPublishers.noBody());
        else builder.header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(payload));
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void dispatcherRoutesToAnnotatedControllers() {
        var registration = servletContext.getServletRegistration("dispatcherServlet");
        assertNotNull(registration);
        assertTrue(registration.getMappings().contains("/"));
        assertEquals(DispatcherServlet.class.getName(), registration.getClassName());
        Set<String> paths = mappings.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().getBeanType().isAnnotationPresent(RestController.class))
                .flatMap(entry -> entry.getKey().getPatternValues().stream()).collect(Collectors.toSet());
        assertTrue(paths.containsAll(Set.of("/books", "/books/{id}", "/comments", "/api/books", "/api/comments")));
    }

    @Test
    void canonicalAndApiCatalogPathsReturnSameJson() throws Exception {
        var canonical = send("GET", "/books?sort=id,asc", null);
        var alias = send("GET", "/api/books?sort=id,asc", null);
        assertEquals(200, canonical.statusCode());
        assertEquals(200, alias.statusCode());
        assertTrue(canonical.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        JsonNode page = json.readTree(canonical.body());
        assertEquals(2, page.path("size").asInt());
        assertEquals(page, json.readTree(alias.body()));
        assertEquals("Кобзар", page.path("items").get(0).path("title").asText());
    }

    @Test
    void commentCrudAppearsOnBookDetail() throws Exception {
        var created = send("POST", "/comments", """
                {"bookId":1,"author":"Олена","text":"Початковий відгук"}
                """);
        assertEquals(201, created.statusCode());
        JsonNode first = json.readTree(created.body());
        long id = first.path("id").asLong();
        assertTrue(id > 0);
        String path = "/comments/" + id + "?bookId=1";
        var updated = send("PUT", path, """
                {"author":"Олена","text":"Уточнений відгук"}
                """);
        assertEquals(200, updated.statusCode());
        JsonNode edited = json.readTree(updated.body());
        assertEquals(first.path("createdAt"), edited.path("createdAt"));
        assertEquals("Уточнений відгук", edited.path("text").asText());
        var detail = send("GET", "/books/1", null);
        assertEquals(200, detail.statusCode());
        assertEquals(edited, json.readTree(detail.body()).path("comments").path("items").get(0));
        assertEquals(1, json.readTree(detail.body()).path("book").path("id").asLong());
        var deleted = send("DELETE", path, null);
        assertEquals(204, deleted.statusCode());
        assertEquals("", deleted.body());
        assertEquals(404, send("DELETE", path, null).statusCode());
    }

    @Test
    void errorsRetainHttpSemanticsAndJsonPayload() throws Exception {
        for (var invalid : java.util.List.of(
                send("GET", "/books?page=oops", null), send("POST", "/comments", "{"),
                send("POST", "/comments", "{\"bookId\":1,\"author\":\"\",\"text\":\"x\"}"))) {
            assertEquals(400, invalid.statusCode());
            assertTrue(json.readTree(invalid.body()).has("error"));
        }
        assertEquals(404, send("GET", "/books/999999", null).statusCode());
        var wrongMethod = send("DELETE", "/books", null);
        assertEquals(405, wrongMethod.statusCode());
        assertTrue(wrongMethod.headers().firstValue("Allow").orElseThrow().contains("GET"));
    }
}
