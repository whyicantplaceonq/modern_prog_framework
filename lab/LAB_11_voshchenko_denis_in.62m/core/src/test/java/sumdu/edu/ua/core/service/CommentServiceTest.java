package sumdu.edu.ua.core.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exceptions.*;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommentServiceTest {
    private final Instant now = Instant.parse("2026-09-10T12:00:00Z");
    private final CommentRepositoryPort repo = mock(CommentRepositoryPort.class);
    private final CatalogService catalog = mock(CatalogService.class);
    private final CommentService service = new CommentService(catalog, repo, Clock.fixed(now, ZoneOffset.UTC));

    @Test void negativeOrZeroIdentifiersDoNotAccessStorage() {
        assertThrows(InvalidCommentDeleteException.class, () -> service.delete(0, 2, now));
        assertThrows(InvalidCommentDeleteException.class, () -> service.delete(2, -1, now));
        verifyNoInteractions(repo, catalog);
    }

    @Test void missingOrFutureTimestampDoesNotAccessStorage() {
        assertThrows(InvalidCommentDeleteException.class, () -> service.delete(1, 2, null));
        assertThrows(InvalidCommentDeleteException.class, () -> service.delete(1, 2, now.plusNanos(1)));
        verifyNoInteractions(repo, catalog);
    }

    @Test void expiredRequestDoesNotAccessStorage() {
        assertThrows(CommentTooOldException.class, () -> service.delete(1, 2, now.minusSeconds(86400).minusNanos(1)));
        verifyNoInteractions(repo, catalog);
    }

    @Test void exact24HourBoundaryCanBeDeleted() {
        Instant boundary = now.minusSeconds(86400);
        when(repo.find(1, 2)).thenReturn(Optional.of(new Comment(2, 1, "a", "b", boundary, null)));
        when(repo.delete(1, 2)).thenReturn(true);
        service.delete(1, 2, boundary);
        verify(repo).delete(1, 2);
    }

    @Test void storedCreationTimeAlsoEnforcesAgeLimit() {
        when(repo.find(1, 2)).thenReturn(Optional.of(new Comment(2, 1, "a", "b", now.minusSeconds(86401), null)));
        assertThrows(CommentTooOldException.class, () -> service.delete(1, 2, now));
        verify(repo, never()).delete(1, 2);
    }

    @Test void blankOrOversizedCommentIsRejectedBeforeWrite() {
        assertThrows(InvalidCommentTextException.class, () -> service.update(1, 2, "a", "  "));
        assertThrows(InvalidCommentTextException.class, () -> service.add(1, "a", "x".repeat(1001)));
        assertEquals(1000, service.validateText("x".repeat(1000)).length());
        verifyNoInteractions(repo);
    }
}
