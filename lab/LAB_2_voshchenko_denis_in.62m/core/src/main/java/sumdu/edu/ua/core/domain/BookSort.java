package sumdu.edu.ua.core.domain;

import java.util.Locale;

public record BookSort(Field field, Direction direction) {
    public enum Field { ID, TITLE, AUTHOR, PUBYEAR }
    public enum Direction { ASC, DESC }

    public static BookSort parse(String sort) {
        String[] parts = (sort == null ? "id,desc" : sort).toUpperCase(Locale.ROOT).split(",", -1);
        if (parts.length > 2) throw new IllegalArgumentException("Expected field[,asc|desc]");
        return new BookSort(Field.valueOf(parts[0]), parts.length == 1 ? Direction.ASC : Direction.valueOf(parts[1]));
    }
}
