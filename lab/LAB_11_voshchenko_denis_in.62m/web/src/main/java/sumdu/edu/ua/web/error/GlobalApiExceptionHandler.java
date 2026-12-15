package sumdu.edu.ua.web.error;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import sumdu.edu.ua.core.service.DomainException;
import sumdu.edu.ua.core.exceptions.BookNotFoundException;
import sumdu.edu.ua.core.exceptions.CommentTooOldException;
import sumdu.edu.ua.core.exceptions.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exceptions.InvalidCommentTextException;

@RestControllerAdvice(annotations = org.springframework.web.bind.annotation.RestController.class)
public class GlobalApiExceptionHandler extends ResponseEntityExceptionHandler {
    public record ErrorInfo(int status, String message) {}
    public record ErrorResponse(ErrorInfo error) {}

    private static final Logger LOG = LoggerFactory.getLogger(GlobalApiExceptionHandler.class);

    @ExceptionHandler({InvalidCommentDeleteException.class,
            CommentTooOldException.class, InvalidCommentTextException.class})
    public ResponseEntity<Map<String, String>> invalidComment(DomainException ex) {
        LOG.warn("Comment rejected: {}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<Map<String, String>> bookMissing(DomainException ex) {
        LOG.info("Book lookup failed: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<Object> domainError(DomainException ex) {
        HttpStatus status = switch (ex.kind()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
        };
        LOG.warn("HTTP {}: {}", status.value(), ex.getMessage());
        return ResponseEntity.status(status).body(error(status, ex.getMessage()));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        HttpStatus known = HttpStatus.resolve(status.value());
        String message = known == null ? "HTTP error" : known.getReasonPhrase();
        if (status.is5xxServerError()) LOG.error("HTTP {} {}", status.value(), request.getDescription(false), ex);
        else LOG.warn("HTTP {} {}", status.value(), request.getDescription(false));
        return super.handleExceptionInternal(ex, error(status, message), headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception ex, WebRequest request) {
        LOG.error("HTTP 500 {}", request.getDescription(false), ex);
        var status = HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status).body(error(status, status.getReasonPhrase()));
    }

    private static ErrorResponse error(HttpStatusCode status, String message) {
        return new ErrorResponse(new ErrorInfo(status.value(), message));
    }
}