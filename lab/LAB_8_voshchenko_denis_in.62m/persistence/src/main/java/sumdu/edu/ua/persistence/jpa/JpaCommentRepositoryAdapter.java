package sumdu.edu.ua.persistence.jpa;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.*;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import java.time.Instant;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaCommentRepositoryAdapter implements CommentRepositoryPort {
    private final CommentRepository comments;
    private final BookRepository books;
    private final CommentAuthorRegistry authors;

    public JpaCommentRepositoryAdapter(CommentRepository comments, BookRepository books, CommentAuthorRegistry authors) {
        this.comments = comments;
        this.books = books;
        this.authors = authors;
    }

    @Override
    public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
        var pageable = org.springframework.data.domain.PageRequest.of(request.page(), request.size(),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var result = since == null
                ? comments.findByBookIdAndAuthorContainingIgnoreCase(bookId, author, pageable)
                : comments.findByBookIdAndAuthorContainingIgnoreCaseAndCreatedAtGreaterThanEqual(bookId, author, since, pageable);
        return new Page<>(result.map(JpaCommentRepositoryAdapter::domain).getContent(), request.page(),
                request.size(), result.getTotalElements());
    }

    @Override
    public Optional<Comment> find(long bookId, long commentId) {
        return comments.findByBookIdAndId(bookId, commentId).map(JpaCommentRepositoryAdapter::domain);
    }

    @Override
    @Transactional
    public Comment add(long bookId, String author, String text, Instant createdAt) {
        return domain(comments.save(new CommentEntity(books.getReferenceById(bookId),
                authors.resolve(author), author, text, createdAt)));
    }

    @Override
    @Transactional
    public Optional<Comment> update(long bookId, long commentId, String author, String text) {
        return comments.findByBookIdAndId(bookId, commentId).map(comment -> {
            comment.author = author;
            comment.user = authors.resolve(author);
            comment.text = text;
            return domain(comment);
        });
    }

    @Override
    @Transactional
    public boolean delete(long bookId, long commentId) {
        return comments.deleteByBookIdAndId(bookId, commentId) != 0;
    }

    static Comment domain(CommentEntity comment) {
        return new Comment(comment.id, comment.book.getId(), comment.author, comment.text, comment.createdAt,
                comment.user == null ? null : comment.user.getId());
    }
}
