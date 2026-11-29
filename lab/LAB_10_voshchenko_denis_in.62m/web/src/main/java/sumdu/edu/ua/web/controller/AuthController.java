package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import sumdu.edu.ua.core.security.AccountService;
import sumdu.edu.ua.core.service.DomainException;

@Controller
public class AuthController {
    private final AccountService accounts;
    public AuthController(AccountService accounts) { this.accounts = accounts; }

    @GetMapping("/") public String home() { return "redirect:/books"; }
    @GetMapping("/login") public String login() { return "auth/login"; }
    @GetMapping("/register") public String registration() { return "auth/register"; }

    @PostMapping("/register")
    public String register(@RequestParam String email, @RequestParam String password,
                           @RequestParam(defaultValue = "") String nickname, Model model,
                           HttpServletResponse response) {
        try {
            accounts.register(email, password, nickname);
        } catch (DomainException e) {
            response.setStatus(e.kind() == DomainException.Kind.CONFLICT ? 409 : 400);
            model.addAttribute("registrationFailed", true);
            model.addAttribute("email", email);
            model.addAttribute("nickname", nickname);
            return "auth/register";
        }
        return "redirect:/login?registered";
    }

    @GetMapping("/confirm")
    public String confirm(@RequestParam(required = false) String code, @RequestParam(required = false) String token,
                          HttpServletResponse response) {
        String value = code != null ? code : token;
        if (value != null && !value.isBlank() && accounts.confirm(value)) return "redirect:/login?confirmed";
        response.setStatus(400);
        return "auth/confirm-error";
    }

    @RequestMapping("/403") @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden() { return "error/403"; }

    @GetMapping("/404") @ResponseStatus(HttpStatus.NOT_FOUND)
    public String missing() { return "error/404"; }
}