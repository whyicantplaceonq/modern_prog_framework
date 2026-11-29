package sumdu.edu.ua.core.service;

import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.domain.*;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import static sumdu.edu.ua.core.service.DomainException.Kind.*;

@Service
public class CatalogService {
    private final CatalogRepositoryPort books;

    public CatalogService(CatalogRepositoryPort books) {
        this.books = books;
    }

    public Page<Book> list(String q, int page, int size, String sort) {
        BookSort order;
        try {
            order = BookSort.parse(sort);
        } catch (IllegalArgumentException e) {
            throw new DomainException(INVALID, "Unknown sort field or direction");
        }
        return books.search(q == null ? "" : q.strip(), Validation.page(page, size), order);
    }

    public Book get(long id) {
        Validation.id(id);
        return books.findById(id).orElseThrow(() -> new sumdu.edu.ua.core.exceptions.BookNotFoundException("Книгу не знайдено"));
    }

    public Book update(long id, String title, String author, int pubYear) {
        Validation.id(id);
        if (pubYear < 1) throw new DomainException(INVALID, "pubYear must be positive");
        return books.update(id, Validation.text(title, 255, "title"), Validation.text(author, 255, "author"), pubYear)
                .orElseThrow(() -> new sumdu.edu.ua.core.exceptions.BookNotFoundException("Книгу не знайдено"));
    }

    public void delete(long id) {
        Validation.id(id);
        if (!books.delete(id)) throw new sumdu.edu.ua.core.exceptions.BookNotFoundException("Книгу не знайдено");
    }

    public Book add(String title, String author, int pubYear) {
        if (pubYear < 1) throw new DomainException(INVALID, "pubYear must be positive");
        return books.add(Validation.text(title, 255, "title"), Validation.text(author, 255, "author"), pubYear);
    }
}
