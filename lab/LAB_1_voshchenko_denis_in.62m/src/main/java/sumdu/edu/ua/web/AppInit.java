package sumdu.edu.ua.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import sumdu.edu.ua.db.CommentDao;

import java.sql.SQLException;

public final class AppInit implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        try {
            new CommentDao().init();
        } catch (SQLException error) {
            throw new IllegalStateException("Failed to initialize guestbook", error);
        }
    }
}
