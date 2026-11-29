package sumdu.edu.ua.core.port;

public interface RepositoryProvider {
    CatalogRepositoryPort catalog();
    CommentRepositoryPort comments();
}
