package sumdu.edu.ua.web.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import java.net.URI;

@RestController
@RequestMapping(value = {"/books", "/api/books"}, produces = MediaType.APPLICATION_JSON_VALUE)
public class BooksController {
    public record NewBook(String title, String author, int pubYear) {}
    public record BookDetails(Book book, Page<Comment> comments) {}

    private final CatalogService books;
    private final CommentService comments;

    public BooksController(CatalogService books, CommentService comments) {
        this.books = books;
        this.comments = comments;
    }

    @GetMapping
    public ResponseEntity<Page<Book>> list(@RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "${catalog.page-size}") int size,
            @RequestParam(value = "sort", defaultValue = "id,desc") String sort) {
        return ResponseEntity.ok(books.list(query, page, size, sort));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookDetails> detail(@PathVariable("id") long id,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "${catalog.page-size}") int size) {
        var book = books.get(id);
        var reviews = comments.list(id, null, null, page, size);
        return ResponseEntity.ok(new BookDetails(book, reviews));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Book> add(@RequestBody NewBook input) {
        var book = books.add(input.title(), input.author(), input.pubYear());
        return ResponseEntity.created(URI.create("/books/" + book.id())).body(book);
    }
}