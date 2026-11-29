package sumdu.edu.ua.web.http;

import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import jakarta.servlet.http.*;
import jakarta.servlet.ServletException;
import java.io.IOException;

public final class BooksServlet extends HttpServlet {
    private final CatalogService books;
    private final CommentService comments;
    private final int pageSize;

    public BooksServlet(CatalogService books, CommentService comments, int pageSize) {
        this.books = books;
        this.comments = comments;
        this.pageSize = pageSize;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Http.only(req, res, "GET");
        if (Http.collection(req)) {
            Views.catalog(req, res, Http.books(req, books, pageSize));
        } else {
            long bookId = Http.pathId(req);
            Views.detail(req, res, books.get(bookId), Http.comments(req, bookId, comments, pageSize));
        }
    }
}