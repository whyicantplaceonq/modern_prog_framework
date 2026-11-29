package sumdu.edu.ua.web.mail;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.web.config.EmailFreemarkerConfig;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class EmailTemplateProcessorTest {
    private static final String LOGO = "https://raw.githubusercontent.com/example/catalog/main/logo.png";
    private final EmailTemplateProcessor templates = new EmailTemplateProcessor(
            new EmailFreemarkerConfig().emailFreemarkerConfiguration());

    @Test void rendersIncludedLayoutsAndEscapesBookAndComments() {
        var model = Map.of("title", "A < B", "author", "A & B", "year", 1999, "added", "2026-11-29 10:30 UTC",
                "logoUrl", LOGO, "comments", List.of("<review>"), "bookUrl", "https://catalog.example.test/comments?bookId=9&lang=en");
        var html = templates.processTemplate("new_book.ftl", model);
        assertThat(html).contains("Раритетне видання!", "1999", "A &lt; B", "A &amp; B", "&lt;review&gt;",
                "bookId=9&amp;lang=en", LOGO, "BookApp ·", "2026-11-29 10:30 UTC");
    }

    @Test void applicationBundlesItsOwnReadablePng() throws Exception {
        var image = javax.imageio.ImageIO.read(getClass().getResource("/static/img/logo.png"));
        assertThat(image.getWidth()).isEqualTo(300);
        assertThat(image.getHeight()).isEqualTo(88);
    }

    @Test void year2000IsNotRareAndOptionalBlocksAreOmitted() {
        var html = templates.processTemplate("new_book.ftl", Map.of("title", "Boundary", "author", "T", "year", 2000, "added", "today", "logoUrl", LOGO));
        assertThat(html).contains("2000").doesNotContain("Раритетне видання!", "Коментарі:", "Переглянути книгу");
    }

    @Test void sendsUtf8HtmlWithTimestampFromInjectedClock() throws Exception {
        var sender = mock(JavaMailSender.class);
        var message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        var clock = Clock.fixed(Instant.parse("2026-11-29T19:18:30Z"), ZoneOffset.UTC);
        var service = new MailService(sender, templates, clock, "catalog@example.test", "reader@example.test",
                URI.create("http://127.0.0.1:19000"), URI.create("http://127.0.0.1:19000/img/logo.png"));
        service.sendNewBookEmail(new Book(17, "Тіні", "Автор", 1911));
        verify(sender).send(message);
        message.saveChanges();
        assertThat(message.isMimeType("text/html")).isTrue();
        assertThat(message.getContentType()).containsIgnoringCase("UTF-8");
        assertThat(message.getSubject()).isEqualTo("Нова книга в каталозі");
        assertThat((String) message.getContent()).contains("Тіні", "2026-11-29 19:18 UTC", "http://127.0.0.1:19000/comments?bookId=17",
                "http://127.0.0.1:19000/img/logo.png");
    }
}