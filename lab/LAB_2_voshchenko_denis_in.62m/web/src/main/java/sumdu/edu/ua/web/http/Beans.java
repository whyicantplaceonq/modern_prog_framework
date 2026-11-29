package sumdu.edu.ua.web.http;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import sumdu.edu.ua.core.port.RepositoryProvider;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Clock;
import java.util.ServiceLoader;

public final class Beans implements ServletContextListener {
    public record Services(CatalogService catalog, CommentService comments) {}

    @Override
    public void contextInitialized(ServletContextEvent event) {
        var provider = ServiceLoader.load(RepositoryProvider.class).findFirst().orElseThrow();
        var books = provider.catalog();
        var services = new Services(new CatalogService(books), new CommentService(books, provider.comments(), Clock.systemUTC()));
        event.getServletContext().setAttribute(Services.class.getName(), services);
    }

    static Services from(ServletContext context) {
        return (Services) context.getAttribute(Services.class.getName());
    }
}