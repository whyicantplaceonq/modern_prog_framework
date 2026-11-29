package sumdu.edu.ua.core.domain;

import java.util.List;

public record Page<T>(List<T> items, int page, int size, long total) {
    public Page {
        items = List.copyOf(items);
    }
}
