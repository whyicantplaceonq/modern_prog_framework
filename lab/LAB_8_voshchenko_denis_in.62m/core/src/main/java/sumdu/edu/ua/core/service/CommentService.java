package sumdu.edu.ua.core.service;

import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import static sumdu.edu.ua.core.service.DomainException.Kind.*;

@Service
public final class CommentService {
    private final CatalogService catalog;
    private final CommentRepositoryPort comments;
    private final Clock clock;

    public CommentService(CatalogService catalog, CommentRepositoryPort comments, Clock clock) {
        this.catalog = catalog;
        this.comments = comments;
        this.clock = clock;
    }

    public Page<Comment> list(long bookId, String author, Instant since, int page, int size) {
        catalog.get(bookId);
        return comments.list(bookId, author == null ? "" : author.strip(), since, Validation.page(page, size));
    }

    public Comment add(long bookId, String author, String text) {
        catalog.get(bookId);
        return comments.add(bookId, Validation.text(author, 64, "author"), Validation.text(text, 1000, "text"), clock.instant());
    }

    public Comment update(long bookId, long commentId, String author, String text) {
        Validation.id(bookId);
        Validation.id(commentId);
        return comments.update(bookId, commentId, Validation.text(author, 64, "author"), Validation.text(text, 1000, "text"))
                .orElseThrow(() -> new DomainException(NOT_FOUND, "Comment not found for this book"));
    }

    public void delete(long bookId, long commentId) {
        Validation.id(bookId);
        Validation.id(commentId);
        var comment = comments.find(bookId, commentId)
                .orElseThrow(() -> new DomainException(NOT_FOUND, "Comment not found for this book"));
        Instant now = clock.instant();
        Instant expires = comment.createdAt().plus(Duration.ofHours(24));
        if (now.isBefore(comment.createdAt()) || !now.isBefore(expires)) {
            throw new DomainException(CONFLICT, "The 24-hour deletion window is closed");
        }
        if (!comments.delete(bookId, commentId)) {
            throw new DomainException(NOT_FOUND, "Comment already deleted");
        }
    }
}
