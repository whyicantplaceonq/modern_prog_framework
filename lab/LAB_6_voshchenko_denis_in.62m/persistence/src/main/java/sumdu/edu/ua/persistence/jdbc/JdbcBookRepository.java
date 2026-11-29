package sumdu.edu.ua.persistence.jdbc;

import org.springframework.stereotype.Repository;
import sumdu.edu.ua.core.domain.*;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Optional;

@Repository
public class JdbcBookRepository implements CatalogRepositoryPort {
    private static final String MATCH = " FROM books WHERE LOCATE(LOWER(?), LOWER(title)) > 0 OR LOCATE(LOWER(?), LOWER(author)) > 0";
    private final Db database;

    JdbcBookRepository(Db database) {
        this.database = database;
    }

    private static Book read(ResultSet row) throws SQLException {
        return new Book(row.getLong("id"), row.getString("title"), row.getString("author"), row.getInt("pub_year"));
    }

    public Optional<Book> findById(long id) {
        return database.execute(connection -> {
            try (var query = connection.prepareStatement("SELECT id, title, author, pub_year FROM books WHERE id=?")) {
                query.setLong(1, id);
                try (var rows = query.executeQuery()) {
                    return rows.next() ? Optional.of(read(rows)) : Optional.empty();
                }
            }
        });
    }

    public Page<Book> search(String text, PageRequest page, BookSort sort) {
        String column = switch (sort.field()) {
            case ID -> "id";
            case TITLE -> "title";
            case AUTHOR -> "author";
            case PUBYEAR -> "pub_year";
        };
        String order = column + " " + sort.direction() + (sort.field() == BookSort.Field.ID ? "" : ", id");
        return database.execute(connection -> {
            connection.setTransactionIsolation(java.sql.Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);
            long total;
            try (var count = connection.prepareStatement("SELECT COUNT(*)" + MATCH)) {
                count.setString(1, text);
                count.setString(2, text);
                try (var rows = count.executeQuery()) {
                    rows.next();
                    total = rows.getLong(1);
                }
            }
            var items = new ArrayList<Book>();
            try (var query = connection.prepareStatement("SELECT id, title, author, pub_year" + MATCH
                    + " ORDER BY " + order + " LIMIT ? OFFSET ?")) {
                query.setString(1, text);
                query.setString(2, text);
                query.setInt(3, page.size());
                query.setLong(4, page.offset());
                try (var rows = query.executeQuery()) {
                    while (rows.next()) items.add(read(rows));
                }
            }
            connection.commit();
            return new Page<>(items, page.page(), page.size(), total);
        });
    }

    public Book add(String title, String author, int pubYear) {
        return database.execute(connection -> {
            String sql = "INSERT INTO books(title, author, pub_year) VALUES (?, ?, ?)";
            try (var insert = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, title);
                insert.setString(2, author);
                insert.setInt(3, pubYear);
                insert.executeUpdate();
                try (var keys = insert.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Missing generated book ID");
                    return new Book(keys.getLong(1), title, author, pubYear);
                }
            }
        });
    }
}
