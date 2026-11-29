package sumdu.edu.ua.web.http;

import jakarta.servlet.http.*;
import sumdu.edu.ua.web.error.HttpProblem;
import java.io.IOException;

public final class BooksServlet extends HttpServlet {
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException {
        Http.only(req, res, "GET");
        if (!"/books".equals(req.getServletPath()) && !"/".equals(req.getServletPath())) {
            throw new HttpProblem(404, "Маршрут не знайдено");
        }
        if (Http.collection(req)) {
            Views.catalog(req, res, Http.books(req));
        } else {
            long bookId = Http.pathId(req);
            Views.detail(req, res, Beans.from(getServletContext()).catalog().get(bookId), Http.comments(req, bookId));
        }
    }
}