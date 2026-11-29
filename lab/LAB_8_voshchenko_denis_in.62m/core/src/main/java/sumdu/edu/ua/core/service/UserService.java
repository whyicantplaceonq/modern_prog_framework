package sumdu.edu.ua.core.service;

import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import java.util.List;

@Service
public class UserService {
    private final UserRepositoryPort repository;

    public UserService(UserRepositoryPort repository) {
        this.repository = repository;
    }

    public User get(long id) {
        Validation.id(id);
        return repository.findById(id).orElseThrow(UserService::missing);
    }

    public User get(String name) {
        return repository.findByUsername(name).orElseThrow(UserService::missing);
    }

    public List<UserComment> comments(long id) {
        return repository.comments(id);
    }

    private static DomainException missing() {
        return new DomainException(DomainException.Kind.NOT_FOUND, "User not found");
    }
}
