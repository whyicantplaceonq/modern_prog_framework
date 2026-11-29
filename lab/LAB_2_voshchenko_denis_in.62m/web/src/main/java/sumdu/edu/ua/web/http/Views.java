package sumdu.edu.ua.web.http;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import sumdu.edu.ua.core.domain.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class Views {
    private Views() {}

    private static String safe(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static void catalog(HttpServletRequest req, HttpServletResponse res, Page<Book> page) throws IOException {
        String base = safe(req.getContextPath());
        StringBuilder html = new StringBuilder("<h1>Каталог книг</h1>");
        html.append("<form method='get' action='").append(base).append("/books'><label>Назва або автор ")
                .append("<input name='q' type='search' value='").append(safe(req.getParameter("q")))
                .append("'></label> <label>Сортування <select name='sort'>");
        String current = req.getParameter("sort");
        if (current == null) current = "id,desc";
        String[][] fields = {{"id","Номер"}, {"title","Назва"}, {"author","Автор"}, {"pubYear","Рік"}};
        for (String[] field : fields) {
            for (String direction : List.of("asc","desc")) {
                String value = field[0] + "," + direction;
                html.append("<option value='").append(value).append("'");
                if (current.equalsIgnoreCase(value)) html.append(" selected");
                html.append(">").append(field[1]).append(direction.equals("asc") ? " ↑" : " ↓").append("</option>");
            }
        }
        html.append("</select></label> <label>На сторінці <input name='size' type='number' min='1' max='100' value='")
                .append(page.size()).append("'></label> <button>Знайти</button></form>");
        if (page.items().isEmpty()) html.append("<p>Книг не знайдено.</p>");
        for (Book book : page.items()) {
            html.append("<article><h2><a href='").append(base).append("/books/").append(book.id()).append("'>")
                    .append(safe(book.title())).append("</a></h2><p>").append(safe(book.author())).append(" · ")
                    .append(book.pubYear()).append("</p></article>");
        }
        pagination(req, page, html);
        render(res, "Каталог книг", html);
    }

    static void detail(HttpServletRequest req, HttpServletResponse res, Book book, Page<Comment> comments) throws IOException {
        String base = safe(req.getContextPath());
        String action = base + "/comments";
        StringBuilder html = new StringBuilder("<a href='").append(base).append("/books'>← До каталогу</a><h1>")
                .append(safe(book.title())).append("</h1><p>").append(safe(book.author())).append(" · ")
                .append(book.pubYear()).append("</p><h2>Коментарі</h2>");
        if (comments.items().isEmpty()) html.append("<p>Ще немає коментарів.</p>");
        for (Comment comment : comments.items()) {
            html.append("<article><b>").append(safe(comment.author())).append("</b><small> · ")
                    .append(comment.createdAt()).append("</small><p class='comment'>").append(safe(comment.text())).append("</p>");
            if (Instant.now().isBefore(comment.createdAt().plus(Duration.ofHours(24)))) {
                html.append("<form method='post' action='").append(action).append("'>")
                        .append(hidden("bookId", book.id())).append(hidden("commentId", comment.id()))
                        .append("<input type='hidden' name='_method' value='delete'><button>Видалити</button></form>");
            }
            html.append("</article>");
        }
        pagination(req, comments, html);
        html.append("<h2>Додати коментар</h2><form method='post' action='").append(action).append("'>")
                .append(hidden("bookId", book.id()))
                .append("<label>Автор <input name='author' required maxlength='64'></label>")
                .append("<label>Текст <textarea name='text' required maxlength='1000'></textarea></label>")
                .append("<button>Додати</button></form>");
        render(res, book.title(), html);
    }

    private static String hidden(String name, long id) {
        return "<input type='hidden' name='" + name + "' value='" + id + "'>";
    }

    private static void pagination(HttpServletRequest req, Page<?> page, StringBuilder html) {
        long pages = page.total() == 0 ? 1 : (page.total() - 1) / page.size() + 1;
        html.append("<nav aria-label='Сторінки'>");
        if (page.page() > 0) html.append("<a href='").append(pageLink(req,page.page()-1)).append("'>Назад</a> ");
        html.append("Сторінка ").append(1L + page.page()).append(" з ").append(pages);
        if (page.page() + 1L < pages) html.append(" <a href='").append(pageLink(req,page.page()+1)).append("'>Далі</a>");
        html.append("</nav>");
    }

    private static String pageLink(HttpServletRequest req, int page) {
        List<String> query = new ArrayList<>();
        query.add("page=" + page);
        for (String key : List.of("q", "size", "sort", "bookId", "author", "since")) {
            if (req.getParameter(key) != null)
                query.add(key + "=" + URLEncoder.encode(req.getParameter(key), StandardCharsets.UTF_8));
        }
        return "?" + String.join("&amp;", query);
    }

    private static void render(HttpServletResponse res, String title, StringBuilder body) throws IOException {
        res.setContentType("text/html;charset=UTF-8");
        res.getWriter().print("""
                <!doctype html><html lang='uk'><head><meta charset='UTF-8'>
                <meta name='viewport' content='width=device-width, initial-scale=1'><title>""" + safe(title) + """
                </title><style>
                *{box-sizing:border-box}body{background:#f6f6ee;color:#193f32;margin:0;font:1rem/1.55 "Segoe UI",sans-serif}
                main{max-width:58rem;margin:auto;padding:2.5rem 1.25rem}h1,h2{font-family:Georgia,serif;line-height:1.15}
                h1{font-size:clamp(2rem,5vw,3.4rem);margin:.55em 0}h2{margin:.45em 0}a{color:#1c5a45}
                article{padding:.85rem 0;border-bottom:1px solid #c9d4c9}article p{margin:.3rem 0}
                form{display:flex;flex-wrap:wrap;align-items:end;gap:.65rem;margin:.8rem 0}
                label{display:grid;gap:.25rem;font-weight:600}input,select,textarea,button{font:inherit;
                color:inherit;padding:.45rem .65rem;border:1px solid #82998a;border-radius:.3rem}
                button{background:#245440;color:white;cursor:pointer}textarea{min-height:4rem}
                nav{margin:1rem 0}nav a{margin:.4rem}.comment{white-space:pre-wrap;overflow-wrap:anywhere}
                </style></head><body><main>""" + body + "</main></body></html>");
    }
}