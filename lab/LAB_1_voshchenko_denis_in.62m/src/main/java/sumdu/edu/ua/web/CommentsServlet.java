package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.db.CommentDao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

public final class CommentsServlet extends HttpServlet {
    private static final Logger LOG = LoggerFactory.getLogger(CommentsServlet.class);
    private final CommentDao dao = new CommentDao();
    private final ObjectMapper json = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            var comments = dao.list();
            response.setContentType("application/json;charset=UTF-8");
            json.writeValue(response.getWriter(), comments);
        } catch (SQLException error) {
            LOG.error("Cannot read comments", error);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DB error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String author = request.getParameter("author");
        String text = request.getParameter("text");
        author = author == null ? "" : author.strip();
        text = text == null ? "" : text.strip();
        if (author.isEmpty() || author.length() > 64 || text.isEmpty() || text.length() > 1000) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Expected author (1-64) and text (1-1000)");
            return;
        }
        try {
            long id = dao.add(author, text);
            LOG.info("New comment: id={}, author={}, length={}", id, author.replaceAll("\\p{Cntrl}", " "), text.length());
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
        } catch (SQLException error) {
            LOG.error("Cannot save comment", error);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DB error");
        }
    }
}
