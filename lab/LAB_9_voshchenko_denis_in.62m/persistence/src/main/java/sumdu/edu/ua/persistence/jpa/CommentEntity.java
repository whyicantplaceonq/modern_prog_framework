package sumdu.edu.ua.persistence.jpa;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "comments")
public class CommentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false) BookEntity book;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id") UserEntity user;
    @Column(nullable = false, length = 64) String author;
    @Column(nullable = false, length = 1000) String text;
    @Column(name = "created_at", nullable = false) Instant createdAt;


    protected CommentEntity() {}

    CommentEntity(BookEntity book, UserEntity user, String author, String text, Instant createdAt) {
        this.book = book;
        this.user = user;
        this.author = author;
        this.text = text;
        this.createdAt = createdAt;
    }
}
