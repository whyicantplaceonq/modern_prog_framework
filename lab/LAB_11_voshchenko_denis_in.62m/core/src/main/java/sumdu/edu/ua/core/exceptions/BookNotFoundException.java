package sumdu.edu.ua.core.exceptions;

import sumdu.edu.ua.core.service.DomainException;

public final class BookNotFoundException extends DomainException {
    public BookNotFoundException(String message) {
        super(Kind.NOT_FOUND, message);
    }
}
