package sumdu.edu.ua.core.exceptions;

import sumdu.edu.ua.core.service.DomainException;

public final class CommentTooOldException extends DomainException {
    public CommentTooOldException(String message) {
        super(Kind.INVALID, message);
    }
}
