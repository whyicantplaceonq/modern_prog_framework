package sumdu.edu.ua.web.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import sumdu.edu.ua.core.security.AccountService;

import java.io.IOException;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private static final Logger LOG = LoggerFactory.getLogger(SecurityConfig.class);
    @Bean public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean public ApplicationRunner initialAdmin(AccountService accounts,
            @Value("${LAB_ADMIN_EMAIL:}") String email, @Value("${LAB_ADMIN_PASSWORD:}") String password) {
        return args -> {
            if (email.isBlank() != password.isBlank()) throw new IllegalStateException("Set both admin environment variables");
            if (!email.isBlank()) accounts.bootstrapAdmin(email, password);
        };
    }

    @Bean
    public SecurityFilterChain catalogSecurity(HttpSecurity http) throws Exception {
        var login = new LoginUrlAuthenticationEntryPoint("/login");
        http.authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/login", "/register", "/confirm", "/403", "/404", "/error",
                        "/catalog.css", "/css/**", "/js/**", "/img/**", "/images/**", "/webjars/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                .requestMatchers("/h2-console/**").denyAll()
                .requestMatchers("/api/**", "/books/new", "/books/add", "/books/*/edit", "/books/*/delete").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/", "/books", "/books/**", "/comments", "/comments/**",
                        "/user/**", "/users/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/books/**", "/comments/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login")
                .successHandler((req, res, auth) -> {
                    LOG.info("Login succeeded for {}", safe(auth.getName()));
                    res.sendRedirect(req.getContextPath() + "/books");
                })
                .failureHandler((req, res, failure) -> {
                    LOG.warn("Login rejected");
                    res.sendRedirect(req.getContextPath() + "/login?error");
                }).permitAll())
            .logout(logout -> logout.logoutSuccessHandler((req, res, auth) -> {
                if (auth != null) LOG.info("Logout for {}", safe(auth.getName()));
                res.sendRedirect(req.getContextPath() + "/login?logout");
            }))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((req, res, ex) -> {
                    if (api(req)) apiError(res, 401); else login.commence(req, res, ex);
                })
                .accessDeniedHandler((req, res, ex) -> {
                    if (api(req)) {
                        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                        apiError(res, auth == null || !auth.isAuthenticated() ||
                            auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken ? 401 : 403);
                    } else {
                        res.setStatus(403);
                        req.getRequestDispatcher("/403").forward(req, res);
                    }
                }));
        return http.build();
    }

    private static boolean api(HttpServletRequest req) {
        return req.getRequestURI().startsWith(req.getContextPath() + "/api/");
    }

    private static String safe(String value) {
        return value.replace('\r', '_').replace('\n', '_');
    }

    private static void apiError(HttpServletResponse res, int status) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        String message = status == 401 ? "Unauthorized" : "Forbidden";
        res.getWriter().printf("{\"error\":{\"status\":%d,\"message\":\"%s\"}}", status, message);
    }
}