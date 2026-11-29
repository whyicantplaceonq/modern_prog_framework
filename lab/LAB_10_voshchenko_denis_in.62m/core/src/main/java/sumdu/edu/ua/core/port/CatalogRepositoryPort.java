package sumdu.edu.ua.core.port;

import sumdu.edu.ua.core.domain.*;
import java.util.Optional;

public interface CatalogRepositoryPort {
    Page<Book> search(String query, PageRequest request, BookSort sort);
    Optional<Book> findById(long id);
    Optional<Book> update(long id, String title, String author, int pubYear);
    boolean delete(long id);
    Book add(String title, String author, int pubYear);
}
