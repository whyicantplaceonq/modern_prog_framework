package sumdu.edu.ua.persistence.jpa;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, unique = true, length = 64) String username;
    @Column(nullable = false) String password;
    @Column(nullable = false, length = 16) String role;
    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    List<CommentEntity> comments = new ArrayList<>();

    public Long getId() { return id; }

    protected UserEntity() {}

    UserEntity(String username) {
        this.username = username;
        this.password = "!";
        this.role = "USER";
    }
}
