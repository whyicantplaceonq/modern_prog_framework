package sumdu.edu.ua.persistence.jdbc;

import sumdu.edu.ua.core.port.*;

public final class JdbcRepositoryProvider implements RepositoryProvider {
    private final JdbcBookRepository catalog;
    private final JdbcCommentRepository comments;

    public JdbcRepositoryProvider() {
        this(System.getProperty("catalog.db.url", "jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE"));
    }

    JdbcRepositoryProvider(String url) {
        var database = new Db(url);
        DbInit.initialize(database);
        catalog = new JdbcBookRepository(database);
        comments = new JdbcCommentRepository(database);
    }

    public CatalogRepositoryPort catalog() {
        return catalog;
    }

    public CommentRepositoryPort comments() {
        return comments;
    }
}
