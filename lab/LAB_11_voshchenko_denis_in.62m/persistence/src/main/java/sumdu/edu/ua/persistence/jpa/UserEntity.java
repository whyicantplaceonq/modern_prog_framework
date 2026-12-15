package sumdu.edu.ua.persistence.jpa;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@lombok.NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Entity
@Table(name = "users")
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "author_key", unique = true, length = 64) String username;
    @Column(nullable = false, unique = true, length = 128) String email;
    @Column(nullable = false, length = 128) String nickname;
    @Column(nullable = false) boolean verified;
    @Column(name = "verification_token", unique = true, length = 64) String verificationToken;
    @Column(nullable = false) String password;
    @Column(nullable = false, length = 16) String role;
    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    List<CommentEntity> comments = new ArrayList<>();

    public Long getId() { return id; }



    UserEntity(String username) {
        this.username = username;
        this.nickname = username;
        this.email = java.util.UUID.randomUUID() + "@contacts.invalid";
        this.password = "!";
        this.role = "USER";
    }
}
