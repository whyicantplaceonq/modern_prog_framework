package sumdu.edu.ua.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import io.javalin.json.JavalinJackson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.port.RepositoryProvider;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.DomainException;

import java.time.Clock;
import java.util.Map;
import java.util.ServiceLoader;

public final class JavalinBookApp {
    private static final Logger LOG = LoggerFactory.getLogger(JavalinBookApp.class);

    public static Javalin create() {
        var provider = ServiceLoader.load(RepositoryProvider.class).findFirst().orElseThrow();
        var books = provider.catalog();
        var catalog = new CatalogService(books);
        var comments = new CommentService(books, provider.comments(), Clock.systemUTC());
        var mapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        var app = Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson(mapper, false));
            config.staticFiles.add("/public");
        });

        app.before(ctx -> LOG.info("{} {}", ctx.method(), ctx.path()));
        new CatalogController(catalog, comments).register(app);
        app.exception(DomainException.class, (e, ctx) -> {
            int status = switch (e.kind()) {
                case INVALID -> 400;
                case NOT_FOUND -> 404;
                case CONFLICT -> 409;
            };
            clientError(ctx, status, e.getMessage());
        });
        app.exception(JsonProcessingException.class, (e, ctx) -> clientError(ctx, 400, "Некоректне тіло JSON"));
        app.exception(HttpResponseException.class, (e, ctx) -> clientError(ctx, e.getStatus(), e.getMessage()));
        app.exception(Exception.class, (e, ctx) -> {
            LOG.error("HTTP 500 {} {}", ctx.method(), ctx.path(), e);
            error(ctx, 500, "Внутрішня помилка сервера");
        });

        return app;
    }

    public static void main(String[] args) throws InterruptedException {
        var app = create().start(Integer.parseInt(System.getProperty("app.port", "8080")));
        try {
            app.jettyServer().server().join();
        } finally {
            app.stop();
        }
    }

    private static void clientError(Context ctx, int status, String message) {
        LOG.warn("HTTP {} {} {}", status, ctx.method(), ctx.path());
        error(ctx, status, message);
    }

    private static void error(Context ctx, int status, String message) {
        ctx.status(status).json(Map.of("error", Map.of("status", status, "message", message)));
    }
}