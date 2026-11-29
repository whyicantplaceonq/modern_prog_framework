package sumdu.edu.ua.web.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.error.ErrorFilter;
import sumdu.edu.ua.web.http.BooksApiServlet;
import sumdu.edu.ua.web.http.BooksServlet;
import sumdu.edu.ua.web.http.CommentsServlet;

import java.time.Clock;

@Configuration
public class ServletConfig {
    private final int pageSize;

    public ServletConfig(@Value("${catalog.page-size}") int pageSize) {
        if (pageSize < 1 || pageSize > 100) throw new IllegalArgumentException("catalog.page-size must be 1..100");
        this.pageSize = pageSize;
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ServletRegistrationBean<BooksServlet> booksServlet(CatalogService books, CommentService comments) {
        return new ServletRegistrationBean<>(new BooksServlet(books, comments, pageSize), "", "/books/*");
    }

    @Bean
    public ServletRegistrationBean<BooksApiServlet> booksApiServlet(CatalogService books) {
        return new ServletRegistrationBean<>(new BooksApiServlet(books, pageSize), "/api/books/*");
    }

    @Bean
    public ServletRegistrationBean<CommentsServlet> commentsServlet(CatalogService books, CommentService comments) {
        return new ServletRegistrationBean<>(new CommentsServlet(books, comments, pageSize), "/comments/*", "/api/comments/*");
    }

    @Bean
    public FilterRegistrationBean<ErrorFilter> errorFilter() {
        var registration = new FilterRegistrationBean<>(new ErrorFilter());
        registration.addUrlPatterns("/*");
        return registration;
    }
}