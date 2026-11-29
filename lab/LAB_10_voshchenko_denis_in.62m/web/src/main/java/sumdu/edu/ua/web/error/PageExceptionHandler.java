package sumdu.edu.ua.web.error;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sumdu.edu.ua.core.service.DomainException;
import sumdu.edu.ua.core.exceptions.BookNotFoundException;
import sumdu.edu.ua.core.exceptions.CommentTooOldException;
import sumdu.edu.ua.core.exceptions.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exceptions.InvalidCommentTextException;
import sumdu.edu.ua.web.controller.BooksController;
import sumdu.edu.ua.web.controller.CommentPagesController;
import sumdu.edu.ua.web.controller.UserController;

@ControllerAdvice(assignableTypes = {BooksController.class, CommentPagesController.class, UserController.class})
public class PageExceptionHandler {
    @ExceptionHandler({InvalidCommentDeleteException.class,
            CommentTooOldException.class, InvalidCommentTextException.class,
            BookNotFoundException.class})
    public String businessFailure(DomainException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", ex.getMessage());
        redirect.addFlashAttribute("errorStatus", ex.kind() == DomainException.Kind.NOT_FOUND ? 404 : 400);
        return "redirect:/catalog-error";
    }

    @ExceptionHandler(DomainException.class)
    public ModelAndView domain(DomainException ex) {
        return switch (ex.kind()) {
            case NOT_FOUND -> error(HttpStatus.NOT_FOUND, "error.missing");
            case INVALID -> error(HttpStatus.BAD_REQUEST, "error.request");
            case CONFLICT -> error(HttpStatus.CONFLICT, "error.expired");
        };
    }

    @ExceptionHandler({ServletRequestBindingException.class, MethodArgumentTypeMismatchException.class})
    public ModelAndView invalidParameters() {
        return error(HttpStatus.BAD_REQUEST, "error.request");
    }

    private ModelAndView error(HttpStatus status, String key) {
        var view = new ModelAndView("page-error");
        view.setStatus(status);
        view.addObject("errorKey", key);
        return view;
    }
}