package sumdu.edu.ua.persistence.jdbc;

import org.springframework.stereotype.Repository;
import sumdu.edu.ua.core.domain.*;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Optional;

@Repository
public class JdbcCommentRepository implements CommentRepositoryPort {
    private static final String COLUMNS = "id, book_id, author, text, created_at";
    private final Db database;

    JdbcCommentRepository(Db database) {
        this.database = database;
    }

    private static Comment read(ResultSet row) throws SQLException {
        Instant created = row.getObject("created_at", OffsetDateTime.class).toInstant();
        return new Comment(row.getLong("id"), row.getLong("book_id"), row.getString("author"), row.getString("text"), created);
    }

    public Optional<Comment> find(long bookId, long commentId) {
        return database.execute(connection -> {
            try (var query = connection.prepareStatement("SELECT " + COLUMNS + " FROM comments WHERE book_id=? AND id=?")) {
                query.setLong(1, bookId);
                query.setLong(2, commentId);
                try (var rows = query.executeQuery()) {
                    return rows.next() ? Optional.of(read(rows)) : Optional.empty();
                }
            }
        });
    }

    private static int filter(PreparedStatement query, long bookId, String author, Instant since) throws SQLException {
        query.setLong(1, bookId);
        query.setString(2, author);
        if (since == null) return 3;
        query.setObject(3, since.atOffset(ZoneOffset.UTC));
        return 4;
    }

    public Page<Comment> list(long bookId, String author, Instant since, PageRequest page) {
        String where = " FROM comments WHERE book_id=? AND LOCATE(LOWER(?), LOWER(author)) > 0"
                + (since == null ? "" : " AND created_at >= ?");
        return database.execute(connection -> {
            connection.setTransactionIsolation(java.sql.Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);
            long total;
            try (var count = connection.prepareStatement("SELECT COUNT(*)" + where)) {
                filter(count, bookId, author, since);
                try (var rows = count.executeQuery()) {
                    rows.next();
                    total = rows.getLong(1);
                }
            }
            var items = new ArrayList<Comment>();
            try (var query = connection.prepareStatement("SELECT " + COLUMNS + where
                    + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?")) {
                int next = filter(query, bookId, author, since);
                query.setInt(next, page.size());
                query.setLong(next + 1, page.offset());
                try (var rows = query.executeQuery()) {
                    while (rows.next()) items.add(read(rows));
                }
            }
            connection.commit();
            return new Page<>(items, page.page(), page.size(), total);
        });
    }

    public Comment add(long bookId, String author, String text, Instant createdAt) {
        return database.execute(connection -> {
            String sql = "INSERT INTO comments(book_id, author, text, created_at) VALUES (?, ?, ?, ?)";
            try (var insert = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                insert.setLong(1, bookId);
                insert.setString(2, author);
                insert.setString(3, text);
                insert.setObject(4, createdAt.atOffset(ZoneOffset.UTC));
                insert.executeUpdate();
                try (var keys = insert.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Missing generated comment ID");
                    return new Comment(keys.getLong(1), bookId, author, text, createdAt);
                }
            }
        });
    }

    public Optional<Comment> update(long bookId, long commentId, String author, String text) {
        String sql = "SELECT " + COLUMNS + " FROM FINAL TABLE ("
                + "UPDATE comments SET author=?, text=? WHERE book_id=? AND id=?)";
        return database.execute(connection -> {
            try (var update = connection.prepareStatement(sql)) {
                update.setString(1, author);
                update.setString(2, text);
                update.setLong(3, bookId);
                update.setLong(4, commentId);
                try (var rows = update.executeQuery()) {
                    return rows.next() ? Optional.of(read(rows)) : Optional.empty();
                }
            }
        });
    }

    public boolean delete(long bookId, long commentId) {
        return database.execute(connection -> {
            try (var query = connection.prepareStatement("DELETE FROM comments WHERE book_id=? AND id=?")) {
                query.setLong(1, bookId);
                query.setLong(2, commentId);
                return query.executeUpdate() == 1;
            }
        });
    }
}
