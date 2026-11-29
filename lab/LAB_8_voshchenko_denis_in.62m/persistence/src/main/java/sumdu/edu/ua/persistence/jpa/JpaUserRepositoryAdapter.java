package sumdu.edu.ua.persistence.jpa;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaUserRepositoryAdapter implements UserRepositoryPort {
    private final UserRepository users;
    private final CommentRepository comments;

    public JpaUserRepositoryAdapter(UserRepository users, CommentRepository comments) {
        this.users = users;
        this.comments = comments;
    }

    @Override
    public Optional<User> findById(long id) {
        return users.findById(id).map(JpaUserRepositoryAdapter::domain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return users.findByUsername(username).map(JpaUserRepositoryAdapter::domain);
    }

    @Override
    public List<UserComment> comments(long id) {
        return comments.findByUserIdOrderByCreatedAtDescIdDesc(id).stream()
                .map(c -> new UserComment(JpaCommentRepositoryAdapter.domain(c),
                        JpaCatalogRepositoryAdapter.domain(c.book))).toList();
    }

    private static User domain(UserEntity user) {
        return new User(user.id, user.username, user.role);
    }
}
