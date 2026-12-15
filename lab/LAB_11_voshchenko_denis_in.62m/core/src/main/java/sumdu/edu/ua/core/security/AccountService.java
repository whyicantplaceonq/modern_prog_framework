package sumdu.edu.ua.core.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.port.MailPort;
import sumdu.edu.ua.core.service.DomainException;
import static sumdu.edu.ua.core.service.DomainException.Kind.*;

@Service
public class AccountService implements UserDetailsService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final AccountStore accounts;
    private final PasswordEncoder passwords;
    private final MailPort mail;

    public AccountService(AccountStore accounts, PasswordEncoder passwords, MailPort mail) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.mail = mail;
    }

    @Transactional
    public void register(String email, String rawPassword, String nickname) {
        String login = validate(email, rawPassword);
        String name = nickname == null || nickname.isBlank() ? login : nickname.strip();
        if (name.length() > 128) throw new DomainException(INVALID, "Nickname is too long");
        String code = UUID.randomUUID().toString();
        try {
            accounts.insert(login, name, passwords.encode(rawPassword), "USER", false, digest(code));
        } catch (DataIntegrityViolationException duplicate) {
            throw new DomainException(CONFLICT, "Email is already registered");
        }
        mail.sendVerificationEmail(login, code);
    }

    @Transactional
    public boolean confirm(String code) {
        return code != null && !code.isBlank() && accounts.verify(digest(code));
    }

    @Transactional
    public void bootstrapAdmin(String email, String rawPassword) {
        String login = validate(email, rawPassword);
        var existing = accounts.find(login);
        if (existing.isPresent()) {
            if (!"ADMIN".equals(existing.get().role())) throw new IllegalStateException("Administrator email already in use");
            return;
        }
        accounts.insert(login, "Адміністратор", passwords.encode(rawPassword), "ADMIN", true, null);
    }

    public String nickname(String email) {
        return accounts.find(normalize(email)).map(AccountStore.Credentials::nickname).orElse("");
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        var user = accounts.find(normalize(email)).orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return User.withUsername(user.email()).password(user.hash()).roles(user.role())
                .disabled(!user.verified()).build();
    }

    private static String normalize(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }

    private static String validate(String email, String password) {
        String login = normalize(email);
        if (login.length() > 128 || !EMAIL.matcher(login).matches())
            throw new DomainException(INVALID, "Invalid email");
        if (password == null || password.isBlank() || password.length() < 6 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new DomainException(INVALID, "Password must have at least 6 characters and at most 72 UTF-8 bytes");
        return login;
    }

    private static String digest(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
