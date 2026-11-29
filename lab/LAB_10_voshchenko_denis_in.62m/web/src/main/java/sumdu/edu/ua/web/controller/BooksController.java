package sumdu.edu.ua.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sumdu.edu.ua.web.mail.BookCreationService;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import sumdu.edu.ua.core.service.CatalogService;

@Controller
@RequestMapping("/books")
public class BooksController {
    public static class BookForm {
        private String title;
        private String author;
        private Integer pubYear;

        public String getTitle() { return title; }
        public void setTitle(String value) { title = value; }
        public String getAuthor() { return author; }
        public void setAuthor(String value) { author = value; }
        public Integer getPubYear() { return pubYear; }
        public void setPubYear(Integer value) { pubYear = value; }
    }

    private final CatalogService books;

    private final BookCreationService creation;

    public BooksController(CatalogService books, BookCreationService creation) {
        this.creation = creation;
        this.books = books;
    }

    @GetMapping
    public String list(@RequestParam(value = "q", defaultValue = "") String q,
                       @RequestParam(value = "page", defaultValue = "0") int number,
                       @RequestParam(value = "size", defaultValue = "${catalog.page-size}") int size,
                       Model model) {
        var page = books.list(q, number, size, "id,desc");
        model.addAttribute("q", q);
        model.addAttribute("page", page);
        model.addAttribute("books", page.items());
        return "books";
    }

    @GetMapping("/add")
    public String form(Model model) {
        model.addAttribute("bookForm", new BookForm());
        return "book-form";
    }

    @GetMapping("/new")
    public String alias(Model model) {
        form(model);
        return "book-add";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable long id, Model model) {
        var book = books.get(id);
        var form = new BookForm();
        form.setTitle(book.title());
        form.setAuthor(book.author());
        form.setPubYear(book.pubYear());
        model.addAttribute("bookForm", form);
        model.addAttribute("editId", id);
        return "book-form";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id) {
        books.delete(id);
        return "redirect:/books";
    }

    @PostMapping({"", "/add", "/{id}/edit"})
    public String add(@ModelAttribute("bookForm") BookForm form, BindingResult errors, HttpServletResponse response,
                      @PathVariable(required = false) Long id, Model model, RedirectAttributes redirect) {
        checkText(form.getTitle(), "title", 255, errors);
        checkText(form.getAuthor(), "author", 255, errors);
        if (!errors.hasFieldErrors("pubYear") && (form.getPubYear() == null || form.getPubYear() < 1))
            errors.rejectValue("pubYear", "error.year");
        if (errors.hasErrors()) {
            model.addAttribute("editId", id);
            response.setStatus(400);
            return "book-form";
        }
        if (id != null) {
            books.update(id, form.getTitle(), form.getAuthor(), form.getPubYear());
            return "redirect:/books";
        }
        var result = creation.add(form.getTitle(), form.getAuthor(), form.getPubYear());
        if (!result.notified()) redirect.addFlashAttribute("mailFailed", true);
        return "redirect:/books";
    }

    private static void checkText(String value, String field, int limit, BindingResult errors) {
        if (value == null || value.isBlank() || value.strip().length() > limit)
            errors.rejectValue(field, "error.bookText");
    }
}