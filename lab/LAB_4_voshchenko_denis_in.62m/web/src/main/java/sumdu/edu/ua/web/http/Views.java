package sumdu.edu.ua.web.http;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;

import java.io.IOException;

final class Views {
    private Views() {}

    static void catalog(HttpServletRequest req, HttpServletResponse res, Page<Book> page) throws IOException, ServletException {
        req.setAttribute("catalogPage", page);
        req.getRequestDispatcher("/WEB-INF/views/books.jsp").forward(req, res);
    }

    static void detail(HttpServletRequest req, HttpServletResponse res, Book book, Page<Comment> comments) throws IOException, ServletException {
        req.setAttribute("book", book);
        req.setAttribute("commentsPage", comments);
        req.getRequestDispatcher("/WEB-INF/views/book-comments.jsp").forward(req, res);
    }
}