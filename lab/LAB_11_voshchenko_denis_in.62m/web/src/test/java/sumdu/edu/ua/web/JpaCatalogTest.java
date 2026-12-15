package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:lab11-catalog;DB_CLOSE_DELAY=-1",
    "LAB_ADMIN_EMAIL=orm@example.test","LAB_ADMIN_PASSWORD=Test-Only-Password-44"})
@org.springframework.security.test.context.support.WithUserDetails("orm@example.test")
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class JpaCatalogTest {
    @Autowired MockMvc mvc;
    @Autowired CatalogService books;
    @Autowired CommentService comments;
    @Autowired UserService users;

    @Test
    void migrationsSeedBooksAndCatalogStillSupportsPagingAndSearch() throws Exception {
        var result = books.list("ЛІСОВА", 0, 1, "pubYear,desc");
        assertEquals(1, result.total());
        assertEquals("Лісова пісня", result.items().get(0).title());
        mvc.perform(get("/books")).andExpect(status().isOk()).andExpect(view().name("books"));
    }

    @Test
    void formAssociatesCommentWithUserAndShowsBookLink() throws Exception {
        mvc.perform(post("/comments").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).param("bookId", "1")
                .param("author", "Читач").param("text", "Перевірка ORM"))
                .andExpect(status().is3xxRedirection());
        var user = users.get("Читач");
        var id = users.comments(user.id()).get(0).comment().id();
        assertEquals("Кобзар", users.comments(user.id()).get(0).book().title());
        mvc.perform(get("/users/{id}/comments", user.id()))
                .andExpect(status().isOk()).andExpect(view().name("user-comments"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Перевірка ORM")));
        mvc.perform(get("/user/{name}", user.username())).andExpect(status().isOk());
        mvc.perform(get("/users/9999999/comments")).andExpect(status().isNotFound());
        comments.delete(1, id);
        assertTrue(users.comments(user.id()).isEmpty());
    }

    @Test
    void changingAuthorMovesCommentToTheNewUser() {
        var comment = comments.add(2, "Автор тесту", "Перший текст");
        var original = users.get("Автор тесту");
        var updated = comments.update(2, comment.id(), "Інший автор", "Новий текст");
        assertEquals(comment.createdAt(), updated.createdAt());
        assertTrue(users.comments(original.id()).isEmpty());
        assertEquals("Новий текст", users.comments(users.get("Інший автор").id()).get(0).comment().text());
    }
}
