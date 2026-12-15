package sumdu.edu.ua.web.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Instant;

@RestController
public class CommentsController {
    private final CommentService comments;

    public CommentsController(CommentService comments) {
        this.comments = comments;
    }

    @PostMapping("/comments/delete")
    public ResponseEntity<Void> delete(@RequestParam long bookId, @RequestParam long commentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdAt) {
        comments.delete(bookId, commentId, createdAt);
        var location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/comments")
                .queryParam("bookId", bookId).build().toUri();
        return ResponseEntity.status(HttpStatus.FOUND).location(location).build();
    }
}