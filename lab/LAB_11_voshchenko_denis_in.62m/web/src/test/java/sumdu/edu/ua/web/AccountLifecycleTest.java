package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import sumdu.edu.ua.core.security.AccountService;
import sumdu.edu.ua.web.mail.MailService;
import sumdu.edu.ua.core.service.DomainException;
import sumdu.edu.ua.web.mail.MailDeliveryException;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:lab11-lifecycle;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class AccountLifecycleTest {
    @Autowired AccountService accounts;
    @Autowired PasswordEncoder passwords;
    @Autowired JdbcTemplate database;
    @MockBean MailService mail;

    @Test void registrationStoresOnlyDigestsAndConfirmsOnce() {
        String password = UUID.randomUUID().toString();
        String email = "reader@example.test";
        accounts.register("READER@example.test", password, "Читач");
        var user = accounts.loadUserByUsername(email);
        assertThat(user.isEnabled()).isFalse();
        assertThat(passwords.matches(password, user.getPassword())).isTrue();
        assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");
        var code = ArgumentCaptor.forClass(String.class);
        verify(mail).sendVerificationEmail(eq(email), code.capture());
        assertThat(database.queryForObject("select verification_token from users where email=?", String.class, email))
                .hasSize(64).isNotEqualTo(code.getValue());
        assertThat(accounts.confirm(code.getValue())).isTrue();
        assertThat(accounts.confirm(code.getValue())).isFalse();
        assertThat(accounts.loadUserByUsername(email).isEnabled()).isTrue();
        assertThatThrownBy(() -> accounts.register(email, password, "Інше ім’я")).isInstanceOf(DomainException.class);
    }

    @Test void failedMailDeliveryRollsBackRegistration() {
        String email = "retry@example.test";
        doThrow(new MailDeliveryException("test")).when(mail).sendVerificationEmail(eq(email), anyString());
        assertThatThrownBy(() -> accounts.register(email, UUID.randomUUID().toString(), "Reader"))
                .isInstanceOf(MailDeliveryException.class);
        assertThat(database.queryForObject("select count(*) from users where email=?", Integer.class, email)).isZero();
    }

    @Test void preexistingContactCannotLogin() {
        String email = database.queryForObject("select email from users where author_key=?", String.class, "Читач");
        assertThat(accounts.loadUserByUsername(email).isEnabled()).isFalse();
        assertThat(accounts.confirm("unknown")).isFalse();
    }
}
