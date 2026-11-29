package sumdu.edu.ua.web.error;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import sumdu.edu.ua.core.service.DomainException;
import sumdu.edu.ua.web.controller.BooksController;
import sumdu.edu.ua.web.controller.CommentsController;
import sumdu.edu.ua.web.controller.UserController;

@ControllerAdvice(assignableTypes = {BooksController.class, CommentsController.class, UserController.class})
public class PageExceptionHandler {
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