package sumdu.edu.ua.persistence.jpa;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.*;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaCatalogRepositoryAdapter implements CatalogRepositoryPort {
    private final BookRepository repository;

    public JpaCatalogRepositoryAdapter(BookRepository repository) {
        this.repository = repository;
    }

    @Override
    public Page<Book> search(String query, PageRequest request, BookSort sort) {
        String field = switch (sort.field()) {
            case ID -> "id";
            case TITLE -> "title";
            case AUTHOR -> "author";
            case PUBYEAR -> "pubYear";
        };
        Sort order = Sort.by(Sort.Direction.valueOf(sort.direction().name()), field);
        if (!field.equals("id")) order = order.and(Sort.by("id"));
        var pageable = org.springframework.data.domain.PageRequest.of(request.page(), request.size(), order);
        var result = repository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query, query, pageable);
        return new Page<>(result.map(JpaCatalogRepositoryAdapter::domain).getContent(), request.page(),
                request.size(), result.getTotalElements());
    }

    @Override
    public Optional<Book> findById(long id) {
        return repository.findById(id).map(JpaCatalogRepositoryAdapter::domain);
    }

    @Override
    @Transactional
    public Book add(String title, String author, int pubYear) {
        return domain(repository.save(new BookEntity(title, author, pubYear)));
    }

    @Override
    @Transactional
    public Optional<Book> update(long id, String title, String author, int pubYear) {
        return repository.findById(id).map(book -> {
            book.title = title;
            book.author = author;
            book.pubYear = pubYear;
            return domain(book);
        });
    }

    @Override
    @Transactional
    public boolean delete(long id) {
        return repository.findById(id).map(book -> {
            repository.delete(book);
            return true;
        }).orElse(false);
    }

    static Book domain(BookEntity book) {
        return new Book(book.getId(), book.getTitle(), book.getAuthor(), book.getPubYear());
    }
}
