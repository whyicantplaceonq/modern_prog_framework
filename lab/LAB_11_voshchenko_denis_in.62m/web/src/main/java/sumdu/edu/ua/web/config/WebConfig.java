package sumdu.edu.ua.web.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Clock;
import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final ObjectMapper mapper;

    public WebConfig(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /** Мітки часу округлюються до мікросекунд - точність TIMESTAMP у PostgreSQL, тож збережене значення збігається з поверненим. */
    @Bean public Clock clock() {
        return Clock.tick(Clock.systemUTC(), java.time.Duration.ofNanos(1_000));
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof MappingJackson2HttpMessageConverter json) json.setObjectMapper(mapper);
        }
    }
}