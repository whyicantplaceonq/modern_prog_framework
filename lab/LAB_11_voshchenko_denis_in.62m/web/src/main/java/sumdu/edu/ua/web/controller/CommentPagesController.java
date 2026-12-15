package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.DomainException;

@Controller
public class CommentPagesController {
    private final CatalogService books;
    private final CommentService comments;

    private final int pageSize;

    public CommentPagesController(CatalogService books, CommentService comments,
                              @Value("${catalog.page-size}") int pageSize) {
        this.pageSize = pageSize;
        this.books = books;
        this.comments = comments;
    }

    @GetMapping("/comments")
    public String list(@RequestParam("bookId") long bookId,
                       @RequestParam(value = "page", defaultValue = "0") int number,
                       @RequestParam(value = "size", defaultValue = "${catalog.page-size}") int size, Model model) {
        return details(bookId, number, size, model);
    }

    @GetMapping("/books/{bookId}")
    public String book(@PathVariable long bookId,
                       @RequestParam(value = "page", defaultValue = "0") int number,
                       @RequestParam(value = "size", defaultValue = "${catalog.page-size}") int size, Model model) {
        return details(bookId, number, size, model);
    }

    @PostMapping("/comments")
    public String add(@RequestParam("bookId") long bookId,
                      @RequestParam(value = "author", defaultValue = "") String author,
                      @RequestParam(value = "text", defaultValue = "") String text,
                      HttpServletResponse response, Model model) {
        try {
            comments.add(bookId, author, text);
        } catch (DomainException ex) {
            if (ex.kind() != DomainException.Kind.INVALID) throw ex;
            response.setStatus(400);
            model.addAttribute("errorKey", "error.comment");
            model.addAttribute("author", author);
            model.addAttribute("text", text);
            return details(bookId, 0, pageSize, model);
        }
        return "redirect:/comments?bookId=" + bookId;
    }

    @PostMapping("/comments/delete/html")
    public String delete(@RequestParam long bookId, @RequestParam long commentId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdAt) {
        comments.delete(bookId, commentId, createdAt);
        return "redirect:/comments?bookId=" + bookId;
    }

    @GetMapping("/catalog-error")
    public String displayError(Model model, HttpServletResponse response) {
        if (!model.containsAttribute("errorMessage")) return "redirect:/books";
        response.setStatus((Integer) model.getAttribute("errorStatus"));
        return "page-error";
    }

    private String details(long bookId, int number, int size, Model model) {
        model.addAttribute("book", books.get(bookId));
        var page = comments.list(bookId, null, null, number, size);
        model.addAttribute("page", page);
        model.addAttribute("comments", page.items());
        return "book-comments";
    }
}