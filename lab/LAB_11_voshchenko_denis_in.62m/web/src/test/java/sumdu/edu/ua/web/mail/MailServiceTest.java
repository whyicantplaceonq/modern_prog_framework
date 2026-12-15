package sumdu.edu.ua.web.mail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.web.config.EmailFreemarkerConfig;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class MailServiceTest {
    private static final URI API = URI.create("https://api.resend.test/emails");
    private static final URI BASE = URI.create("https://catalog.example.test");
    private static final URI LOGO = URI.create("https://catalog.example.test/img/logo.png");
    private static final String KEY = "re_test_key_not_real";
    private final ObjectMapper json = new ObjectMapper();
    private final EmailTemplateProcessor templates = new EmailTemplateProcessor(
            new EmailFreemarkerConfig().emailFreemarkerConfiguration());
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-29T19:18:30Z"), ZoneOffset.UTC);
    private final RestTemplate rest = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(rest).build();

    private MailService service(String key, String admin) {
        return new MailService(templates, clock, rest, key, API, "Book App <onboarding@resend.dev>", admin, BASE, LOGO);
    }

    @Test void newBookLetterIsPostedAsJsonWithBearerKey() throws Exception {
        var body = new AtomicReference<String>();
        server.expect(requestTo(API)).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer " + KEY))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(request -> body.set(((org.springframework.mock.http.client.MockClientHttpRequest) request).getBodyAsString()))
                .andRespond(withSuccess("{\"id\":\"1\"}", MediaType.APPLICATION_JSON));
        service(KEY, "owner@example.test").sendNewBookEmail(new Book(17, "Тіні", "Автор", 1911));
        server.verify();
        JsonNode sent = json.readTree(body.get());
        assertThat(sent.get("from").asText()).isEqualTo("Book App <onboarding@resend.dev>");
        assertThat(sent.get("to")).extracting(JsonNode::asText).containsExactly("owner@example.test");
        assertThat(sent.get("subject").asText()).isEqualTo("Нова книга в каталозі");
        assertThat(sent.get("html").asText()).contains("Тіні", "2026-11-29 19:18 UTC",
                "https://catalog.example.test/comments?bookId=17", "https://catalog.example.test/img/logo.png");
    }

    @Test void verificationLetterGoesToRegisteredAddressWithConfirmLink() throws Exception {
        var body = new AtomicReference<String>();
        server.expect(requestTo(API))
                .andExpect(request -> body.set(((org.springframework.mock.http.client.MockClientHttpRequest) request).getBodyAsString()))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        service(KEY, "").sendVerificationEmail("reader@example.test", "code-123");
        JsonNode sent = json.readTree(body.get());
        assertThat(sent.get("to")).extracting(JsonNode::asText).containsExactly("reader@example.test");
        assertThat(sent.get("subject").asText()).isEqualTo("Підтвердження акаунту");
        assertThat(sent.get("html").asText()).contains("https://catalog.example.test/confirm?code=code-123");
    }

    @Test void missingApiKeyFailsWithoutCallingTheService() {
        assertThatThrownBy(() -> service(" ", "owner@example.test").sendNewBookEmail(new Book(1, "T", "A", 2001)))
                .isInstanceOf(MailDeliveryException.class).hasMessageContaining("API key");
        server.verify();
    }

    @Test void missingRecipientFailsWithoutCallingTheService() {
        assertThatThrownBy(() -> service(KEY, "").sendNewBookEmail(new Book(1, "T", "A", 2001)))
                .isInstanceOf(MailDeliveryException.class).hasMessageContaining("recipient");
        server.verify();
    }

    @Test void providerRejectionBecomesMailDeliveryException() {
        server.expect(requestTo(API)).andRespond(withStatus(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                .body("{\"message\":\"You can only send testing emails to your own email address\"}"));
        assertThatThrownBy(() -> service(KEY, "other@example.test").sendNewBookEmail(new Book(1, "T", "A", 2001)))
                .isInstanceOf(MailDeliveryException.class).hasMessageContaining("403");
    }

    @Test void networkFailureBecomesMailDeliveryException() {
        server.expect(requestTo(API)).andRespond(request -> { throw new java.io.IOException("connection reset"); });
        assertThatThrownBy(() -> service(KEY, "owner@example.test").sendNewBookEmail(new Book(1, "T", "A", 2001)))
                .isInstanceOf(MailDeliveryException.class);
    }

    @Test void insecureProviderUrlIsRejected() {
        assertThatThrownBy(() -> new MailService(templates, clock, rest, KEY, URI.create("http://api.example.test/emails"),
                "from", "a@example.test", BASE, LOGO)).isInstanceOf(IllegalArgumentException.class);
    }
}
