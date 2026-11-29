package sumdu.edu.ua.persistence.jpa;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmail(String email);
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update UserEntity u set u.verified=true,u.verificationToken=null where u.verified=false and u.verificationToken=:token")
    int verifyAccount(@org.springframework.data.repository.query.Param("token") String token);
    Optional<UserEntity> findByUsername(String username);
}
