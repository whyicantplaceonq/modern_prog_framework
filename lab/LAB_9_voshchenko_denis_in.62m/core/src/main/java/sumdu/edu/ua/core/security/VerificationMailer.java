package sumdu.edu.ua.core.security;
public interface VerificationMailer {
    void send(String email, String code);
}
