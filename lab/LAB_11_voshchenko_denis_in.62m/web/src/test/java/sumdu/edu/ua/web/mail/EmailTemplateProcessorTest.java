package sumdu.edu.ua.web.mail;

import org.junit.jupiter.api.Test;
import sumdu.edu.ua.web.config.EmailFreemarkerConfig;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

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

    @Test void verificationTemplateContainsConfirmationLinkAndEscapesEmail() {
        var html = templates.processTemplate("verify.ftl", Map.of("email", "a&b@example.test", "logoUrl", LOGO,
                "confirmUrl", "https://catalog.example.test/confirm?code=abc&x=1"));
        assertThat(html).contains("Підтвердження акаунту", "a&amp;b@example.test",
                "https://catalog.example.test/confirm?code=abc&amp;x=1", LOGO);
    }
}
