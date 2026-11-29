package sumdu.edu.ua.web.http;

import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import jakarta.servlet.http.*;
import jakarta.servlet.ServletException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.web.error.HttpProblem;

import java.io.IOException;
import java.util.Locale;

public final class CommentsServlet extends HttpServlet {
    private final CatalogService books;
    private final CommentService comments;
    private final int pageSize;

    public CommentsServlet(CatalogService books, CommentService comments, int pageSize) {
        this.books = books;
        this.comments = comments;
        this.pageSize = pageSize;
    }

    private static final Logger LOG = LoggerFactory.getLogger(CommentsServlet.class);
    private record CommentInput(long bookId, String author, String text) {}

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        boolean api = "/api/comments".equals(req.getServletPath());
        if (!Http.collection(req)) {
            Http.only(req, res, "DELETE");
            remove(req, Http.pathId(req));
            res.setStatus(204);
            return;
        }
        Http.only(req, res, "GET", "POST");
        if ("GET".equals(req.getMethod())) {
            if (!api && req.getParameter("bookId") == null) {
                Http.redirect(res, req.getContextPath() + "/books");
                return;
            }
            long id = Http.id(req.getParameter("bookId"));
            var page = Http.comments(req, id, comments, pageSize);
            if (api) Http.json(res, 200, page);
            else Views.detail(req, res, books.get(id), page);
            return;
        }

        String method = req.getParameter("_method");
        if (method != null) {
            if (api || !"delete".equalsIgnoreCase(method)) throw new HttpProblem(400, "Невідома дія форми");
            long bookId = remove(req, Http.id(req.getParameter("commentId")));
            Http.redirect(res, req.getContextPath() + "/comments?bookId=" + bookId);
            return;
        }
        boolean json = req.getContentType() != null
                && req.getContentType().toLowerCase(Locale.ROOT).startsWith("application/json");
        var input = json ? Http.read(req, CommentInput.class) : new CommentInput(Http.id(req.getParameter("bookId")),
                req.getParameter("author"), req.getParameter("text"));
        var comment = comments.add(input.bookId(), input.author(), input.text());
        LOG.info("Comment created id={} bookId={} textLength={}", comment.id(), input.bookId(), comment.text().length());
        if (api) Http.json(res, 201, comment);
        else Http.redirect(res, req.getContextPath() + "/comments?bookId=" + input.bookId());
    }

    private long remove(HttpServletRequest req, long commentId) {
        long bookId = Http.id(req.getParameter("bookId"));
        comments.delete(bookId, commentId);
        LOG.info("Comment deleted id={} bookId={}", commentId, bookId);
        return bookId;
    }
}