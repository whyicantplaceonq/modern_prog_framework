package sumdu.edu.ua.web;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.exceptions.*;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:lab11-web-exceptions;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
@WithMockUser(username="admin@example.test",roles="ADMIN")
class CommentDeleteExceptionTest {
    @Autowired MockMvc mvc;
    @MockBean CommentService comments;
    @MockBean CatalogService books;
    private static final Instant OLD = Instant.parse("2024-01-01T00:00:00Z");
    private static final String MESSAGE = "Коментар створено більше ніж 24 години тому і не може бути видалений";

    @Test void expiredDeleteIsJson400() throws Exception {
        doThrow(new CommentTooOldException(MESSAGE)).when(comments).delete(1L, 2L, OLD);
        mvc.perform(post("/comments/delete").with(csrf()).param("bookId","1").param("commentId","2").param("createdAt",OLD.toString()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value(MESSAGE));
        verify(comments).delete(1L, 2L, OLD);
    }

    @Test void missingTimestampReachesDomainValidation() throws Exception {
        doThrow(new InvalidCommentDeleteException("createdAt is required")).when(comments).delete(1L,2L,null);
        mvc.perform(post("/comments/delete").with(csrf()).param("bookId","1").param("commentId","2"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("createdAt is required"));
        verify(comments).delete(1L,2L,null);
    }

    @Test void missingBookAndInvalidCommentTextPreserveSpecificMessages() throws Exception {
        when(books.get(999L)).thenThrow(new BookNotFoundException("Книгу не знайдено"));
        mvc.perform(get("/api/books/999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Книгу не знайдено"));
        when(comments.add(1L,"Author","")).thenThrow(new InvalidCommentTextException("Потрібен текст"));
        mvc.perform(post("/api/comments").with(csrf()).contentType("application/json")
                .content("{\"bookId\":1,\"author\":\"Author\",\"text\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Потрібен текст"));
    }

    @Test void htmlFormRedirectsToErrorAndDisplaysEscapedMessage() throws Exception {
        doThrow(new CommentTooOldException(MESSAGE)).when(comments).delete(1L, 2L, OLD);
        var result = mvc.perform(post("/comments/delete/html").with(csrf()).param("bookId","1").param("commentId","2")
                        .param("createdAt",OLD.toString()))
                .andExpect(redirectedUrl("/catalog-error")).andExpect(flash().attribute("errorMessage",MESSAGE)).andReturn();
        mvc.perform(get("/catalog-error").flashAttrs(result.getFlashMap()))
                .andExpect(status().isBadRequest()).andExpect(content().string(org.hamcrest.Matchers.containsString(MESSAGE)));
    }
}