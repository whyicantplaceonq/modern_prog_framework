package sumdu.edu.ua.core.port;

import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserComment;
import java.util.List;
import java.util.Optional;

public interface UserRepositoryPort {
    Optional<User> findById(long id);
    Optional<User> findByUsername(String username);
    List<UserComment> comments(long id);
}
