package sumdu.edu.ua.persistence.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

final class Db {
    private final String url;

    Db(String url) {
        this.url = url;
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("H2 driver missing", e);
        }
    }

    interface Operation<T> {
        T run(Connection connection) throws SQLException;
    }

    <T> T execute(Operation<T> task) {
        try (var connection = DriverManager.getConnection(url, "sa", "")) {
            return task.run(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Catalog database operation failed", e);
        }
    }
}
