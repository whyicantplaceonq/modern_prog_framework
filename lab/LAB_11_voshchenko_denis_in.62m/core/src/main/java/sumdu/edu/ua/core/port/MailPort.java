package sumdu.edu.ua.core.port;

/** Вихідний порт ядра: надсилання листа з кодом підтвердження акаунта. */
public interface MailPort {
    void sendVerificationEmail(String email, String code);
}
