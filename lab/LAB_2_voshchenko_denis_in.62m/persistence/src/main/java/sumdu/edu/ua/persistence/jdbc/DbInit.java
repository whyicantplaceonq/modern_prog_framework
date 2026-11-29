package sumdu.edu.ua.persistence.jdbc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class DbInit {
    private DbInit() {}

    static void initialize(Db db) {
        String schema;
        try (var stream = DbInit.class.getResourceAsStream("/schema.sql")) {
            if (stream == null) throw new IllegalStateException("Missing schema.sql");
            schema = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read schema.sql", e);
        }
        db.execute(connection -> {
            try (var statement = connection.createStatement()) {
                for (String command : schema.split(";")) {
                    if (!command.isBlank()) statement.execute(command);
                }
            }
            return null;
        });
    }
}
