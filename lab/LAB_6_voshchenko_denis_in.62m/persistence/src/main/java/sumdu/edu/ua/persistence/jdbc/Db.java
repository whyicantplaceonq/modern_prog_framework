package sumdu.edu.ua.persistence.jdbc;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Component
final class Db {
    private final String url;

    Db(@Value("${catalog.db.url:jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE}") String url) {
        this.url = url;
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("H2 driver missing", e);
        }
    }

    @PostConstruct
    void initialize() {
        DbInit.initialize(this);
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
