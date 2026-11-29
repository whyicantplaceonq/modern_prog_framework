package sumdu.edu.ua.core.service;

import sumdu.edu.ua.core.domain.PageRequest;
import static sumdu.edu.ua.core.service.DomainException.Kind.INVALID;

final class Validation {
    private Validation() {}

    static String text(String value, int limit, String field) {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty() || clean.length() > limit) {
            throw new DomainException(INVALID, field + " must contain 1 to " + limit + " characters");
        }
        return clean;
    }

    static void id(long value) {
        if (value <= 0) throw new DomainException(INVALID, "ID must be positive");
    }

    static PageRequest page(int page, int size) {
        try {
            return new PageRequest(page, size);
        } catch (IllegalArgumentException e) {
            throw new DomainException(INVALID, e.getMessage());
        }
    }
}
