package sumdu.edu.ua.web.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Instant;

@RestController
@RequestMapping(value = {"/comments", "/api/comments"}, produces = MediaType.APPLICATION_JSON_VALUE)
public class CommentsController {
    public record NewComment(long bookId, String author, String text) {}
    public record EditComment(String author, String text) {}

    private static final Logger LOG = LoggerFactory.getLogger(CommentsController.class);
    private final CommentService comments;

    public CommentsController(CommentService comments) {
        this.comments = comments;
    }

    @GetMapping
    public ResponseEntity<Page<Comment>> list(@RequestParam("bookId") long bookId,
            @RequestParam(value = "author", required = false) String author,
            @RequestParam(value = "since", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "${catalog.page-size}") int size) {
        return ResponseEntity.ok(comments.list(bookId, author, since, page, size));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Comment> create(@RequestBody NewComment input) {
        var saved = comments.add(input.bookId(), input.author(), input.text());
        LOG.info("Comment created id={} bookId={}", saved.id(), saved.bookId());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Comment> update(@PathVariable("id") long id, @RequestParam("bookId") long bookId,
                                         @RequestBody EditComment input) {
        var saved = comments.update(bookId, id, input.author(), input.text());
        LOG.info("Comment updated id={} bookId={}", saved.id(), saved.bookId());
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") long id, @RequestParam("bookId") long bookId) {
        comments.delete(bookId, id);
        LOG.info("Comment deleted id={} bookId={}", id, bookId);
        return ResponseEntity.noContent().build();
    }
}