package sumdu.edu.ua.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.service.UserService;

@Controller
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping("/users/{id}/comments")
    public String byId(@PathVariable long id, Model model) {
        return show(users.get(id), model);
    }

    @GetMapping("/user/{name}")
    public String byName(@PathVariable String name, Model model) {
        return show(users.get(name), model);
    }

    private String show(User user, Model model) {
        model.addAttribute("username", user.username());
        model.addAttribute("comments", users.comments(user.id()));
        return "user-comments";
    }
}
