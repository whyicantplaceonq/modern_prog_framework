package sumdu.edu.ua.web.mail;

import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import sumdu.edu.ua.core.domain.Book;

import java.net.URI;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;

@Service
public class MailService {
    private static final Logger LOG = LoggerFactory.getLogger(MailService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);
    private final JavaMailSender sender;
    private final EmailTemplateProcessor templates;
    private final Clock clock;
    private final String from;
    private final String recipient;
    private final URI baseUrl;
    private final URI logoUrl;

    public MailService(JavaMailSender sender, EmailTemplateProcessor templates, Clock clock,
                       @Value("${app.mail.from}") String from, @Value("${app.mail.admin}") String recipient,
                       @Value("${app.mail.base-url}") URI baseUrl, @Value("${app.mail.logo-url}") URI logoUrl) {
        if (baseUrl.getHost() == null || !Set.of("https", "http").contains(baseUrl.getScheme())
                || baseUrl.getUserInfo() != null || baseUrl.getQuery() != null || baseUrl.getFragment() != null) {
            throw new IllegalArgumentException("app.mail.base-url must be an HTTP(S) application URL");
        }
        this.sender = sender;
        this.templates = templates;
        this.clock = clock;
        this.from = from;
        this.recipient = recipient;
        this.baseUrl = baseUrl;
        boolean localHttp = "http".equalsIgnoreCase(logoUrl.getScheme()) && logoUrl.getHost() != null
                && Set.of("localhost", "127.0.0.1", "[::1]").contains(logoUrl.getHost().toLowerCase(java.util.Locale.ROOT));
        if (logoUrl.getHost() == null || logoUrl.getUserInfo() != null
                || (!"https".equalsIgnoreCase(logoUrl.getScheme()) && !localHttp)) {
            throw new IllegalArgumentException("app.mail.logo-url must use HTTPS or loopback HTTP");
        }
        this.logoUrl = logoUrl;
    }

    public void sendNewBookEmail(Book book) {
        String url = UriComponentsBuilder.fromUri(baseUrl).pathSegment("comments")
                .queryParam("bookId", book.id()).build().toUriString();
        var model = Map.of("title", book.title(), "author", book.author(), "year", book.pubYear(),
                "added", DATE.format(clock.instant()), "bookUrl", url, "logoUrl", logoUrl.toASCIIString());
        String html = templates.processTemplate("new_book.ftl", model);
        var message = sender.createMimeMessage();
        try {
            var helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setValidateAddresses(true);
            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject("Нова книга в каталозі");
            helper.setText(html, true);
        } catch (MessagingException ex) {
            throw new MailPreparationException("Cannot prepare catalog notification", ex);
        }
        sender.send(message);
        LOG.info("Email sent for book id={}", book.id());
    }
}