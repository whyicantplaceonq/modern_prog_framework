package sumdu.edu.ua.web.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.service.CatalogService;

@Service
public class BookCreationService {
    private static final Logger LOG = LoggerFactory.getLogger(BookCreationService.class);
    public record Result(Book book, boolean notified) {}

    private final CatalogService catalog;
    private final MailService mail;

    public BookCreationService(CatalogService catalog, MailService mail) {
        this.catalog = catalog;
        this.mail = mail;
    }

    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public Result add(String title, String author, int year) {
        Book saved = catalog.add(title, author, year);
        try {
            mail.sendNewBookEmail(saved);
            return new Result(saved, true);
        } catch (RuntimeException deliveryFailure) {
            LOG.error("Email failed for saved book id={} ({})", saved.id(), deliveryFailure.getClass().getSimpleName());
            return new Result(saved, false);
        }
    }
}