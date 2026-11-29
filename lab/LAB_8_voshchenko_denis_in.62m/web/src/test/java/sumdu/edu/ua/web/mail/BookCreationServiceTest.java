package sumdu.edu.ua.web.mail;

import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.DomainException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookCreationServiceTest {
    private final CatalogService catalog = mock(CatalogService.class);
    private final MailService mail = mock(MailService.class);
    private final BookCreationService creation = new BookCreationService(catalog, mail);

    @Test void notifiesOnlyAfterInsertAndUsesPersistedBook() {
        var saved = new Book(9, "Title", "Author", 2000);
        when(catalog.add(" Title ", "Author", 2000)).thenReturn(saved);
        var result = creation.add(" Title ", "Author", 2000);
        var calls = inOrder(catalog, mail);
        calls.verify(catalog).add(" Title ", "Author", 2000);
        calls.verify(mail).sendNewBookEmail(saved);
        assertThat(result).isEqualTo(new BookCreationService.Result(saved, true));
    }

    @Test void noMailAfterRejectedInsert() {
        when(catalog.add("", "Author", 2000)).thenThrow(new DomainException(DomainException.Kind.INVALID, "title"));
        assertThatThrownBy(() -> creation.add("", "Author", 2000)).isInstanceOf(DomainException.class);
        verifyNoInteractions(mail);
    }

    @Test void smtpFailurePreservesCreatedBookWithoutRetryingInsert() {
        var saved = new Book(9, "Title", "Author", 2000);
        when(catalog.add("Title", "Author", 2000)).thenReturn(saved);
        doThrow(new MailSendException("Simulated SMTP rejection")).when(mail).sendNewBookEmail(saved);
        var result = creation.add("Title", "Author", 2000);
        assertThat(result.book()).isEqualTo(saved);
        assertThat(result.notified()).isFalse();
        verify(catalog).add("Title", "Author", 2000);
        verifyNoMoreInteractions(catalog);
    }
}