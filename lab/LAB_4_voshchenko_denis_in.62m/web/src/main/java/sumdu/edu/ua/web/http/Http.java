package sumdu.edu.ua.web.http;

import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.*;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.web.error.HttpProblem;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;

final class Http {
    private static final ObjectMapper JSON = new ObjectMapper().registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private Http() {}

    static <T> T read(HttpServletRequest req, Class<T> type) throws IOException {
        try {
            T value = JSON.readValue(req.getInputStream(), type);
            if (value == null) throw new HttpProblem(400, "Потрібен JSON-об’єкт");
            return value;
        } catch (JsonProcessingException e) {
            throw new HttpProblem(400, "Некоректний JSON");
        }
    }

    static void json(HttpServletResponse res, int status, Object value) throws IOException {
        byte[] payload = JSON.writeValueAsBytes(value);
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getOutputStream().write(payload);
    }

    static long id(String raw) {
        try {
            long result = Long.parseLong(raw);
            if (result > 0) return result;
        } catch (NumberFormatException ignored) {}
        throw new HttpProblem(400, "Ідентифікатор має бути додатним цілим числом");
    }

    static boolean collection(HttpServletRequest req) {
        return req.getPathInfo() == null || req.getPathInfo().equals("/");
    }

    static long pathId(HttpServletRequest req) {
        String path = req.getPathInfo();
        if (path == null || path.indexOf('/', 1) >= 0) throw new HttpProblem(404, "Маршрут не знайдено");
        return id(path.substring(1));
    }

    static void only(HttpServletRequest req, HttpServletResponse res, String... methods) {
        for (String method : methods) if (method.equals(req.getMethod())) return;
        res.setHeader("Allow", String.join(", ", methods));
        throw new HttpProblem(405, "Метод не підтримується");
    }

    static int number(HttpServletRequest req, String key, int fallback) {
        String raw = req.getParameter(key);
        if (raw == null) return fallback;
        try { return Integer.parseInt(raw); }
        catch (NumberFormatException e) { throw new HttpProblem(400, "Очікується ціле число: " + key); }
    }

    static Page<Book> books(HttpServletRequest req, CatalogService books, int pageSize) {
        String sort = req.getParameter("sort");
        return books.list(req.getParameter("q"),
                number(req, "page", 0), number(req, "size", pageSize), sort == null ? "id,desc" : sort);
    }

    static Page<Comment> comments(HttpServletRequest req, long bookId, CommentService comments, int pageSize) {
        String raw = req.getParameter("since");
        Instant since = null;
        if (raw != null && !raw.isBlank()) {
            try { since = Instant.parse(raw); }
            catch (DateTimeParseException e) { throw new HttpProblem(400, "Дата since має бути в ISO-8601 UTC"); }
        }
        return comments.list(bookId, req.getParameter("author"), since,
                number(req, "page", 0), number(req, "size", pageSize));
    }

    static void redirect(HttpServletResponse res, String location) {
        res.setStatus(303);
        res.setHeader("Location", res.encodeRedirectURL(location));
    }
}