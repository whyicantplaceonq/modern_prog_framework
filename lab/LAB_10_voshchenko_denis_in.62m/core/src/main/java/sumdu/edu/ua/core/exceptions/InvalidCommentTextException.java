package sumdu.edu.ua.core.exceptions;

import sumdu.edu.ua.core.service.DomainException;

public final class InvalidCommentTextException extends DomainException {
    public InvalidCommentTextException(String message) {
        super(Kind.INVALID, message);
    }
}
