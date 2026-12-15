package sumdu.edu.ua.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import java.time.Clock;

@Configuration
public class ServiceConfig {
    @Bean
    public CommentService commentService(CatalogService books, CommentRepositoryPort comments, Clock clock) {
        return new CommentService(books, comments, clock);
    }
}