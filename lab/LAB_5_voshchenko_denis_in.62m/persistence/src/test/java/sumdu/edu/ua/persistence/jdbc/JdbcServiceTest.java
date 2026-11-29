package sumdu.edu.ua.persistence.jdbc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sumdu.edu.ua.core.service.*;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import static org.junit.jupiter.api.Assertions.*;

class JdbcServiceTest {
    @TempDir Path data;
    private static final Instant START = Instant.parse("2026-05-01T12:00:00Z");

    private record Repositories(JdbcBookRepository catalog, JdbcCommentRepository comments) {}

    private Repositories open() {
        Db db = new Db("jdbc:h2:file:" + data.resolve("guest"));
        db.initialize();
        return new Repositories(new JdbcBookRepository(db), new JdbcCommentRepository(db));
    }

    private CommentService at(Repositories db, Instant instant) {
        return new CommentService(new CatalogService(db.catalog()), db.comments(), Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    void filtersOrdersAndPaginatesBooksWithMatchingTotal() {
        var books = new CatalogService(open().catalog());
        var added = books.add("Щоденник", "Тарас Шевченко", 1861);
        assertEquals(5, added.id());
        var page = books.list("шевЧЕНко", 1, 1, "pubYear,asc");
        assertEquals(2, page.total());
        assertEquals(added, page.items().get(0));
        assertTrue(books.list("шевченко", 2, 1, "id").items().isEmpty());
        assertEquals(0, books.list("%", 0, 10, "id").total());
    }

    @Test
    void filtersCommentsByBookAuthorAndTimestamp() {
        var db = open();
        var created = at(db, START);
        var first = created.add(1, "Олена", "Перший");
        created.add(1, "Павло", "Інший автор");
        created.add(2, "Олена", "Інша книга");
        var second = at(db, START.plusSeconds(10)).add(1, "Олена", "Другий");
        var page = created.list(1, "ЛЕН", START, 0, 1);
        assertEquals(2, page.total());
        assertEquals(second, page.items().get(0));
        assertEquals(first, created.list(1, "ЛЕН", START, 1, 1).items().get(0));
        assertEquals(1, created.list(1, "Олена", START.plusNanos(1), 0, 10).total());
    }

    @Test
    void validatesParametersAndKeepsDatabaseUnchanged() {
        var db = open();
        var books = new CatalogService(db.catalog());
        var comments = at(db, START);
        assertThrows(DomainException.class, () -> books.list("", -1, 10, "id"));
        assertThrows(DomainException.class, () -> books.list("", 0, 101, "id"));
        assertThrows(DomainException.class, () -> books.list("", 0, 10, "missing"));
        assertThrows(DomainException.class, () -> books.add("  ", "Автор", 2020));
        assertThrows(DomainException.class, () -> books.add("Назва", "Автор", 0));
        assertThrows(DomainException.class, () -> comments.add(1, "а".repeat(65), "Текст"));
        assertThrows(DomainException.class, () -> comments.add(1, "Автор", "т".repeat(1001)));
        assertThrows(DomainException.class, () -> comments.add(1, "Автор", "  "));
        assertEquals(0, comments.list(1, "", null, 0, 10).total());
        assertEquals(DomainException.Kind.NOT_FOUND, assertThrows(DomainException.class,
                () -> comments.add(1000, "Автор", "Текст")).kind());
    }

    @Test
    void retainsBooksAndCommentsWhenDatabaseReopens() {
        var db = open();
        var added = new CatalogService(db.catalog()).add("Нова книга", "Автор", 2000);
        var comment = at(db, START).add(added.id(), " Олена ", " Враження ");
        var reopened = open();
        assertEquals(added, new CatalogService(reopened.catalog()).get(added.id()));
        var persisted = at(reopened, START).list(added.id(), "", null, 0, 10).items().get(0);
        assertEquals(comment, persisted);
        assertEquals("Враження", persisted.text());
    }

    @Test
    void allowsDeletionOneNanosecondBeforeDeadline() {
        var db = open();
        var comment = at(db, START).add(1, "Автор", "Текст");
        at(db, START.plus(Duration.ofHours(24)).minusNanos(1)).delete(1, comment.id());
        assertTrue(db.comments().find(1, comment.id()).isEmpty());
    }

    @Test
    void rejectsDeletionAtAndAfterDeadline() {
        var db = open();
        var comment = at(db, START).add(1, "Автор", "Текст");
        for (var age : new Duration[]{Duration.ofHours(24), Duration.ofHours(24).plusNanos(1)}) {
            assertEquals(DomainException.Kind.CONFLICT,
                    assertThrows(DomainException.class, () -> at(db, START.plus(age)).delete(1, comment.id())).kind());
        }
        assertTrue(db.comments().find(1, comment.id()).isPresent());
    }

    @Test
    void editingCommentPreservesIdentityTimeAndBook() {
        var db = open();
        var service = at(db, START);
        var saved = service.add(1, "Автор", "Початковий текст");
        var wrongBook = assertThrows(DomainException.class, () -> service.update(2, saved.id(), "Автор", "Помилка"));
        assertEquals(DomainException.Kind.NOT_FOUND, wrongBook.kind());
        assertThrows(DomainException.class, () -> service.update(1, saved.id(), "Автор", " "));
        assertEquals(saved, db.comments().find(1, saved.id()).orElseThrow());
        var updated = service.update(1, saved.id(), "Читач", "Оновлений текст");
        assertEquals(saved.id(), updated.id());
        assertEquals(saved.createdAt(), updated.createdAt());
        assertEquals("Читач", updated.author());
        assertEquals("Оновлений текст", updated.text());
        assertEquals(updated, open().comments().find(1, saved.id()).orElseThrow());
    }

    @Test
    void rejectsWrongBookAndRepeatedDeletion() {
        var db = open();
        var comments = at(db, START);
        var saved = comments.add(1, "Автор", "Текст");
        assertEquals(DomainException.Kind.NOT_FOUND, assertThrows(DomainException.class,
                () -> comments.delete(2, saved.id())).kind());
        comments.delete(1, saved.id());
        assertEquals(DomainException.Kind.NOT_FOUND, assertThrows(DomainException.class,
                () -> comments.delete(1, saved.id())).kind());
    }
}
