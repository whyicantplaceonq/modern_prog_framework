package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.DomainException;

@Controller
public class CommentsController {
    private final CatalogService books;
    private final CommentService comments;

    private final int pageSize;

    public CommentsController(CatalogService books, CommentService comments,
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

    @PostMapping("/comments/delete")
    public String delete(@RequestParam("bookId") long bookId, @RequestParam("commentId") long commentId,
                         HttpServletResponse response, Model model) {
        try {
            comments.delete(bookId, commentId);
        } catch (DomainException ex) {
            if (ex.kind() != DomainException.Kind.CONFLICT) throw ex;
            response.setStatus(409);
            model.addAttribute("errorKey", "error.expired");
            return details(bookId, 0, pageSize, model);
        }
        return "redirect:/comments?bookId=" + bookId;
    }

    private String details(long bookId, int number, int size, Model model) {
        model.addAttribute("book", books.get(bookId));
        var page = comments.list(bookId, null, null, number, size);
        model.addAttribute("page", page);
        model.addAttribute("comments", page.items());
        return "book-comments";
    }
}