package sumdu.edu.ua.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

@Configuration
public class LanguageConfig implements WebMvcConfigurer {
    private static final Locale UKRAINIAN = Locale.forLanguageTag("uk");
    private static final List<Locale> LANGUAGES = List.of(UKRAINIAN, Locale.ENGLISH, Locale.FRENCH);

    @Bean
    public LocaleResolver localeResolver() {
        var header = new AcceptHeaderLocaleResolver();
        header.setSupportedLocales(LANGUAGES);
        header.setDefaultLocale(UKRAINIAN);
        var cookie = new CookieLocaleResolver("lang");
        cookie.setCookieMaxAge(Duration.ofDays(30));
        cookie.setDefaultLocaleFunction(header::resolveLocale);
        cookie.setRejectInvalidCookies(false);
        return cookie;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        var change = new LocaleChangeInterceptor() {
            @Override protected Locale parseLocaleValue(String value) {
                Locale locale = Locale.forLanguageTag(value);
                if (!LANGUAGES.contains(locale)) throw new IllegalArgumentException("Unsupported language");
                return locale;
            }
        };
        change.setParamName("lang");
        change.setIgnoreInvalidLocale(true);
        registry.addInterceptor(change);
    }
}