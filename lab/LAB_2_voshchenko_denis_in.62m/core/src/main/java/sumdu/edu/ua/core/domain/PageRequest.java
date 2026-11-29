package sumdu.edu.ua.core.domain;

public record PageRequest(int page, int size) {
    public PageRequest {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative; size must be between 1 and 100");
        }
    }

    public long offset() {
        return (long) page * size;
    }
}
