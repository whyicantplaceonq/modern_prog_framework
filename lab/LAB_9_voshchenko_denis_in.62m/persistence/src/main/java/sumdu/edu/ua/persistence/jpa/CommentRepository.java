package sumdu.edu.ua.persistence.jpa;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
    Page<CommentEntity> findByBookIdAndAuthorContainingIgnoreCase(long bookId, String author, Pageable page);
    Page<CommentEntity> findByBookIdAndAuthorContainingIgnoreCaseAndCreatedAtGreaterThanEqual(
            long bookId, String author, Instant since, Pageable page);
    Optional<CommentEntity> findByBookIdAndId(long bookId, long id);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "book")
    List<CommentEntity> findByUserIdOrderByCreatedAtDescIdDesc(long userId);
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("delete from CommentEntity c where c.book.id = :bookId and c.id = :id")
    int deleteByBookIdAndId(long bookId, long id);
}
