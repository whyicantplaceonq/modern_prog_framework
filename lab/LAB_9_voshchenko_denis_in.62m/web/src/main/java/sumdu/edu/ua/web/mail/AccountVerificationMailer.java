package sumdu.edu.ua.web.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import sumdu.edu.ua.core.security.VerificationMailer;

@Component
public class AccountVerificationMailer implements VerificationMailer {
    private final JavaMailSender sender;
    private final String baseUrl;
    private final String from;
    public AccountVerificationMailer(JavaMailSender sender, @Value("${app.mail.base-url}") String baseUrl,
                                     @Value("${app.mail.from}") String from) {
        this.sender = sender;
        this.baseUrl = baseUrl;
        this.from = from;
    }

    @Override
    public void send(String email, String code) {
        var message = new SimpleMailMessage();
        message.setTo(email);
        message.setFrom(from);
        message.setSubject("Підтвердження реєстрації BookApp");
        String link = UriComponentsBuilder.fromUriString(baseUrl).pathSegment("confirm")
                .queryParam("code", code).build().encode().toUriString();
        message.setText("Щоб активувати обліковий запис BookApp, відкрийте посилання:\n" + link);
        sender.send(message);
    }
}