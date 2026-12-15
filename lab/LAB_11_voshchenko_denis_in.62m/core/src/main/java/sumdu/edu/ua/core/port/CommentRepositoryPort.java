package sumdu.edu.ua.core.port;

import sumdu.edu.ua.core.domain.*;
import java.time.Instant;
import java.util.Optional;

public interface CommentRepositoryPort {
    Page<Comment> list(long bookId, String author, Instant since, PageRequest request);
    Optional<Comment> find(long bookId, long commentId);
    Comment add(long bookId, String author, String text, Instant createdAt);
    Optional<Comment> update(long bookId, long commentId, String author, String text);
    boolean delete(long bookId, long commentId);
}
