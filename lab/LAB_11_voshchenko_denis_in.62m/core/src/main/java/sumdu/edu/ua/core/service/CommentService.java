package sumdu.edu.ua.core.service;

import sumdu.edu.ua.core.exceptions.*;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import static sumdu.edu.ua.core.service.DomainException.Kind.*;


public class CommentService {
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
        return comments.add(bookId, Validation.text(author, 64, "author"), validateText(text), clock.instant());
    }

    public Comment update(long bookId, long commentId, String author, String text) {
        Validation.id(bookId);
        Validation.id(commentId);
        return comments.update(bookId, commentId, Validation.text(author, 64, "author"), validateText(text))
                .orElseThrow(() -> new DomainException(NOT_FOUND, "Comment not found for this book"));
    }

    public String validateText(String text) {
        String clean = text == null ? "" : text.strip();
        if (clean.isEmpty() || clean.length() > 1000) {
            throw new InvalidCommentTextException("Коментар має містити від 1 до 1000 символів");
        }
        return clean;
    }

    public void delete(long bookId, long commentId, Instant createdAt) {
        validateIds(bookId, commentId);
        Instant now = clock.instant();
        validateTime(createdAt, now);
        deleteStored(bookId, commentId, now);
    }

    public void delete(long bookId, long commentId) {
        validateIds(bookId, commentId);
        deleteStored(bookId, commentId, clock.instant());
    }

    private void deleteStored(long bookId, long commentId, Instant now) {
        catalog.get(bookId);
        Comment comment = comments.find(bookId, commentId)
                .orElseThrow(() -> new DomainException(NOT_FOUND, "Comment not found for this book"));
        validateTime(comment.createdAt(), now);
        if (!comments.delete(bookId, commentId)) {
            throw new DomainException(NOT_FOUND, "Comment already deleted");
        }
    }

    private static void validateIds(long bookId, long commentId) {
        if (bookId <= 0 || commentId <= 0) {
            throw new InvalidCommentDeleteException("Некоректний ідентифікатор книги або коментаря");
        }
    }

    private static void validateTime(Instant createdAt, Instant now) {
        if (createdAt == null || createdAt.isAfter(now)) {
            throw new InvalidCommentDeleteException("Укажіть коректну дату створення коментаря");
        }
        if (createdAt.isBefore(now.minus(Duration.ofHours(24)))) {
            throw new CommentTooOldException("Коментар створено більше ніж 24 години тому і не може бути видалений");
        }
    }
}
