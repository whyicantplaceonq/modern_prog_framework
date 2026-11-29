package sumdu.edu.ua.core.exceptions;

import sumdu.edu.ua.core.service.DomainException;

public final class InvalidCommentDeleteException extends DomainException {
    public InvalidCommentDeleteException(String message) {
        super(Kind.INVALID, message);
    }
}
