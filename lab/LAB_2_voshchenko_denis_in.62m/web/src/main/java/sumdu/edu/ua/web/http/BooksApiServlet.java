package sumdu.edu.ua.web.http;

import jakarta.servlet.http.*;
import sumdu.edu.ua.web.error.HttpProblem;
import java.io.IOException;

public final class BooksApiServlet extends HttpServlet {
    private record BookInput(String title, String author, int pubYear) {}

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!Http.collection(req)) {
            Http.only(req, res, "GET");
            var book = Beans.from(getServletContext()).catalog().get(Http.pathId(req));
            Http.json(res, 200, book);
            return;
        }
        Http.only(req, res, "GET", "POST");
        if ("GET".equals(req.getMethod())) {
            Http.json(res, 200, Http.books(req));
        } else {
            var input = Http.read(req, BookInput.class);
            var book = Beans.from(getServletContext()).catalog().add(input.title(), input.author(), input.pubYear());
            res.setHeader("Location", req.getContextPath() + "/api/books/" + book.id());
            Http.json(res, 201, book);
        }
    }
}