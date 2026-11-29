package sumdu.edu.ua.web.controller;

import java.security.Principal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import sumdu.edu.ua.core.security.AccountService;

@ControllerAdvice(assignableTypes = {AuthController.class, BooksController.class, CommentPagesController.class, UserController.class})
public class UserModelAdvice {
    private final AccountService accounts;
    public UserModelAdvice(AccountService accounts) { this.accounts = accounts; }

    @ModelAttribute("currentUserNickname")
    public String nickname(Principal principal) {
        return principal == null ? "" : accounts.nickname(principal.getName());
    }
}