package sumdu.edu.ua.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Db {
    private static final String DEFAULT_URL = "jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE";

    static {
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException error) {
            throw new IllegalStateException("H2 driver missing", error);
        }
    }

    private Db() {}

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(System.getProperty("guestbook.db.url", DEFAULT_URL), "sa", "");
    }
}
