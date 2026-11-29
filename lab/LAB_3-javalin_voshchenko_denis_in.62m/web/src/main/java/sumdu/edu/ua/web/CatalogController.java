package sumdu.edu.ua.web;

import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Instant;
import java.time.format.DateTimeParseException;

final class CatalogController {
    private static final Logger LOG = LoggerFactory.getLogger(CatalogController.class);
    private final CatalogService catalog;
    private final CommentService comments;

    CatalogController(CatalogService catalog, CommentService comments) {
        this.catalog = catalog;
        this.comments = comments;
    }

    void register(Javalin app) {
        app.get("/api/books", this::getBooks);
        app.get("/api/books/{id}", ctx -> ctx.json(catalog.get(id(ctx.pathParam("id")))));
        app.post("/api/books", this::createBook);
        app.get("/api/comments", this::getComments);
        app.post("/api/comments", this::createComment);
        app.delete("/api/comments/{id}", ctx -> {
            long bookId = id(ctx.queryParam("bookId"));
            long commentId = id(ctx.pathParam("id"));
            comments.delete(bookId, commentId);
            LOG.info("Comment deleted id={} bookId={}", commentId, bookId);
            ctx.status(204);
        });
    }

    private void getBooks(Context ctx) {
        ctx.json(catalog.list(ctx.queryParam("q"), number(ctx, "page", 0), number(ctx, "size", 10), ctx.queryParam("sort")));
    }

    private record BookInput(String title, String author, int pubYear) {}

    private void createBook(Context ctx) {
        var input = body(ctx, BookInput.class);
        var book = catalog.add(input.title(), input.author(), input.pubYear());
        ctx.header("Location", "/api/books/" + book.id()).status(201).json(book);
    }

    private void getComments(Context ctx) {
        String raw = ctx.queryParam("since");
        Instant since = null;
        if (raw != null && !raw.isBlank()) {
            try { since = Instant.parse(raw); }
            catch (DateTimeParseException e) { throw new BadRequestResponse("since має бути датою ISO-8601 UTC"); }
        }
        ctx.json(comments.list(id(ctx.queryParam("bookId")), ctx.queryParam("author"), since,
                number(ctx, "page", 0), number(ctx, "size", 10)));
    }

    private record CommentInput(long bookId, String author, String text) {}

    private void createComment(Context ctx) {
        var input = body(ctx, CommentInput.class);
        var comment = comments.add(input.bookId(), input.author(), input.text());
        LOG.info("Comment created id={} bookId={} textLength={}", comment.id(), comment.bookId(), comment.text().length());
        ctx.status(201).json(comment);
    }

    private static <T> T body(Context ctx, Class<T> type) {
        if (!ctx.body().stripLeading().startsWith("{")) throw new BadRequestResponse("Expected a JSON object");
        return ctx.bodyAsClass(type);
    }

    private static int number(Context ctx, String key, int fallback) {
        String raw = ctx.queryParam(key);
        if (raw == null) return fallback;
        try { return Integer.parseInt(raw); }
        catch (NumberFormatException e) { throw new BadRequestResponse("Очікується ціле число: " + key); }
    }

    private static long id(String value) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) { }
        throw new BadRequestResponse("Потрібен додатний цілий ідентифікатор");
    }
}