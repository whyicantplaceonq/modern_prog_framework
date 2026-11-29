package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "catalog.db.url=jdbc:h2:mem:lab4_context;DB_CLOSE_DELAY=-1",
        "catalog.page-size=2"
})
class CatalogBootTest {
    @Autowired ApplicationContext context;
    @Autowired ServletContext servletContext;
    @Autowired ObjectMapper json;
    @LocalServerPort int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> request(String path, String method, String body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (body == null) builder.method(method, HttpRequest.BodyPublishers.noBody());
        else builder.header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body));
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void contextCreatesUniqueRepositoriesServicesAndUtcClock() {
        assertEquals(1, context.getBeansOfType(CatalogRepositoryPort.class).size());
        assertEquals(1, context.getBeansOfType(CommentRepositoryPort.class).size());
        assertEquals(1, context.getBeansOfType(CatalogService.class).size());
        assertEquals(1, context.getBeansOfType(CommentService.class).size());
        assertEquals(ZoneOffset.UTC, context.getBean(Clock.class).getZone());
        assertEquals("Кобзар", context.getBean(CatalogService.class).get(1).title());
    }

    @Test
    void servletMappingsAreRegisteredProgrammatically() {
        var mappings = servletContext.getServletRegistrations().values().stream()
                .flatMap(registration -> registration.getMappings().stream()).toList();
        assertTrue(mappings.contains("/books/*"));
        assertTrue(mappings.contains("/comments/*"));
        assertTrue(mappings.contains("/api/books/*"));
    }

    @Test
    void missingServletRouteReturnsJsonNotFound() throws Exception {
        var missing = request("/favicon.ico", "GET", null);
        assertEquals(404, missing.statusCode());
        assertEquals(404, json.readTree(missing.body()).path("error").path("status").asInt());
    }

    @Test
    void externalConfigurationChangesPageSize() throws Exception {
        var response = request("/api/books?sort=id,asc", "GET", null);
        assertEquals(200, response.statusCode());
        JsonNode page = json.readTree(response.body());
        assertEquals(2, page.get("items").size());
        assertEquals(2, page.get("size").asInt());
        assertEquals(4, page.get("total").asLong());
    }

    @Test
    void jspRendersUkrainianPaginationAndBookLinkForNewClient() throws Exception {
        var catalog = request("/books?size=1&sort=id,asc", "GET", null);
        assertEquals(200, catalog.statusCode());
        assertTrue(catalog.body().contains("Далі"));
        var link = java.util.regex.Pattern.compile("href=\"([^\"]*/books/1(?:;[^\"]*)?)\"")
                .matcher(catalog.body());
        assertTrue(link.find());
        var detail = request(link.group(1), "GET", null);
        assertEquals(200, detail.statusCode());
        assertTrue(detail.body().contains("Кобзар"));
    }

    @Test
    void servletsUseInjectedServicesToSaveAndRemoveComment() throws Exception {
        var create = request("/api/comments", "POST", """
                {"bookId":1,"author":"Читач","text":"Перевірка Spring DI"}
                """);
        assertEquals(201, create.statusCode());
        var saved = json.readTree(create.body());
        assertEquals("Перевірка Spring DI", saved.get("text").asText());
        long id = saved.get("id").asLong();
        assertEquals(id, context.getBean(CommentService.class).list(1, "", null, 0, 10).items().get(0).id());
        var deleted = request("/api/comments/" + id + "?bookId=1", "DELETE", null);
        assertEquals(204, deleted.statusCode());
        assertEquals("", deleted.body());
        assertTrue(context.getBean(CommentService.class).list(1, "", null, 0, 10).items().isEmpty());
    }
}
