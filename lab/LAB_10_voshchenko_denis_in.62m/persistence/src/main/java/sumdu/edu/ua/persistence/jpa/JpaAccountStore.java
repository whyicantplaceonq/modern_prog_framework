package sumdu.edu.ua.persistence.jpa;

import java.util.Optional;
import org.springframework.stereotype.Repository;
import sumdu.edu.ua.core.security.AccountStore;

@Repository
public class JpaAccountStore implements AccountStore {
    private final UserRepository users;
    public JpaAccountStore(UserRepository users) { this.users = users; }

    public Optional<Credentials> find(String email) {
        return users.findByEmail(email).map(u -> new Credentials(u.email, u.nickname, u.password, u.role, u.verified));
    }

    public void insert(String email, String nickname, String hash, String role, boolean verified, String verificationDigest) {
        UserEntity u = new UserEntity();
        u.email = email;
        u.nickname = nickname;
        u.password = hash;
        u.role = role;
        u.verified = verified;
        u.verificationToken = verificationDigest;
        users.saveAndFlush(u);
    }

    public boolean verify(String verificationDigest) {
        return users.verifyAccount(verificationDigest) == 1;
    }
}
