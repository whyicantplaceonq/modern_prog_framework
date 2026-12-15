package sumdu.edu.ua.web.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.port.MailPort;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Надсилання листів через HTTP API Resend. На хмарних платформах стандартні SMTP-порти (465/587)
 * заблоковані, тому застосунок передає готовий HTML-лист сервісу за HTTPS.
 */
@Service
public class MailService implements MailPort {
    private static final Logger LOG = LoggerFactory.getLogger(MailService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);
    private static final Set<String> LOOPBACK = Set.of("localhost", "127.0.0.1", "[::1]");

    private final EmailTemplateProcessor templates;
    private final Clock clock;
    private final RestTemplate restTemplate;
    private final String apiKey;
    private final URI apiUrl;
    private final String from;
    private final String adminEmail;
    private final URI baseUrl;
    private final URI logoUrl;

    @Autowired
    public MailService(EmailTemplateProcessor templates, Clock clock, RestTemplateBuilder builder,
                       @Value("${mail.resend.api-key:}") String apiKey,
                       @Value("${mail.resend.api-url}") URI apiUrl,
                       @Value("${mail.resend.from}") String from,
                       @Value("${app.mail.admin:}") String adminEmail,
                       @Value("${app.base-url}") URI baseUrl,
                       @Value("${app.mail.logo-url}") URI logoUrl) {
        this(templates, clock, builder.setConnectTimeout(Duration.ofSeconds(5)).setReadTimeout(Duration.ofSeconds(10)).build(),
                apiKey, apiUrl, from, adminEmail, baseUrl, logoUrl);
    }

    MailService(EmailTemplateProcessor templates, Clock clock, RestTemplate restTemplate, String apiKey, URI apiUrl,
                String from, String adminEmail, URI baseUrl, URI logoUrl) {
        if (baseUrl.getHost() == null || !Set.of("https", "http").contains(baseUrl.getScheme())
                || baseUrl.getUserInfo() != null || baseUrl.getQuery() != null || baseUrl.getFragment() != null) {
            throw new IllegalArgumentException("app.base-url must be an HTTP(S) application URL");
        }
        if (!secureOrLoopback(logoUrl)) throw new IllegalArgumentException("app.mail.logo-url must use HTTPS or loopback HTTP");
        if (!secureOrLoopback(apiUrl)) throw new IllegalArgumentException("mail.resend.api-url must use HTTPS or loopback HTTP");
        this.templates = templates;
        this.clock = clock;
        this.restTemplate = restTemplate;
        this.apiKey = apiKey == null ? "" : apiKey.strip();
        this.apiUrl = apiUrl;
        this.from = from;
        this.adminEmail = adminEmail == null ? "" : adminEmail.strip();
        this.baseUrl = baseUrl;
        this.logoUrl = logoUrl;
    }

    @Override
    public void sendVerificationEmail(String email, String code) {
        String confirmUrl = UriComponentsBuilder.fromUri(baseUrl).pathSegment("confirm")
                .queryParam("code", code).build().encode().toUriString();
        Map<String, Object> model = new HashMap<>();
        model.put("confirmUrl", confirmUrl);
        model.put("email", email);
        model.put("logoUrl", logoUrl.toASCIIString());
        sendHtml(email, "Підтвердження акаунту", templates.processTemplate("verify.ftl", model));
    }

    public void sendNewBookEmail(Book book) {
        String url = UriComponentsBuilder.fromUri(baseUrl).pathSegment("comments")
                .queryParam("bookId", book.id()).build().toUriString();
        Map<String, Object> model = Map.of("title", book.title(), "author", book.author(), "year", book.pubYear(),
                "added", DATE.format(clock.instant()), "bookUrl", url, "logoUrl", logoUrl.toASCIIString());
        sendHtml(adminEmail, "Нова книга в каталозі", templates.processTemplate("new_book.ftl", model));
        LOG.info("New book notification sent for book id={}", book.id());
    }

    private void sendHtml(String to, String subject, String html) {
        if (apiKey.isBlank()) {
            LOG.error("Resend API key is not configured. Cannot send email '{}'", subject);
            throw new MailDeliveryException("Resend API key is not configured");
        }
        if (to == null || to.isBlank()) {
            LOG.error("Recipient is not configured. Cannot send email '{}'", subject);
            throw new MailDeliveryException("Mail recipient is not configured");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        Map<String, Object> body = new HashMap<>();
        body.put("from", from);
        body.put("to", List.of(to));
        body.put("subject", subject);
        body.put("html", html);
        try {
            var response = restTemplate.postForEntity(apiUrl, new HttpEntity<>(body, headers), String.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                LOG.error("Failed to send email '{}'. Status: {}", subject, response.getStatusCode().value());
                throw new MailDeliveryException("Resend API error, status " + response.getStatusCode().value());
            }
            LOG.info("Email '{}' accepted by Resend, status {}", subject, response.getStatusCode().value());
        } catch (RestClientResponseException e) {
            LOG.error("Resend rejected email '{}'. Status: {}, body: {}", subject, e.getStatusCode().value(),
                    abbreviate(e.getResponseBodyAsString()));
            throw new MailDeliveryException("Resend API error, status " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            LOG.error("Cannot reach Resend for email '{}': {}", subject, e.getClass().getSimpleName());
            throw new MailDeliveryException("Cannot send email", e);
        }
    }

    private static boolean secureOrLoopback(URI uri) {
        if (uri.getHost() == null || uri.getUserInfo() != null) return false;
        if ("https".equalsIgnoreCase(uri.getScheme())) return true;
        return "http".equalsIgnoreCase(uri.getScheme()) && LOOPBACK.contains(uri.getHost().toLowerCase(Locale.ROOT));
    }

    private static String abbreviate(String text) {
        if (text == null) return "";
        String flat = text.replace('\r', ' ').replace('\n', ' ');
        return flat.length() > 300 ? flat.substring(0, 300) + "…" : flat;
    }
}
