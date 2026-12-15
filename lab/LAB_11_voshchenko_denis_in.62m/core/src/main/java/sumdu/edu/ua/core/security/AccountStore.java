package sumdu.edu.ua.core.security;

import java.util.Optional;

public interface AccountStore {
    record Credentials(String email, String nickname, String hash, String role, boolean verified) {}
    Optional<Credentials> find(String email);
    void insert(String email, String nickname, String hash, String role, boolean verified, String verificationDigest);
    boolean verify(String verificationDigest);
}
