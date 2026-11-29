package sumdu.edu.ua.web;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.LocaleResolver;
import sumdu.edu.ua.web.config.LanguageConfig;

import java.util.Locale;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LocaleResolverTest {
    private final LocaleResolver resolver = new LanguageConfig().localeResolver();

    @Test
    void unsupportedBrowserLanguageFallsBackToUkrainian() {
        var request = new MockHttpServletRequest();
        request.addHeader("Accept-Language", "de-DE");
        request.addPreferredLocale(Locale.GERMANY);
        assertEquals("uk", resolver.resolveLocale(request).getLanguage());
    }

    @Test
    void storedSelectionOverridesBrowserPreference() {
        var request = new MockHttpServletRequest();
        request.addHeader("Accept-Language", "en");
        request.addPreferredLocale(Locale.ENGLISH);
        request.setCookies(new Cookie("lang", "fr"));
        assertEquals(Locale.FRENCH, resolver.resolveLocale(request));
    }
}
