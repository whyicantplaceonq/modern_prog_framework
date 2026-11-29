package sumdu.edu.ua.web.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.NoHandlerFoundException;
import sumdu.edu.ua.core.service.DomainException;

import java.io.IOException;
import java.util.Map;

public final class ErrorFilter implements Filter {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorFilter.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        var req = (HttpServletRequest) request;
        var res = (HttpServletResponse) response;
        req.setCharacterEncoding("UTF-8");
        res.setCharacterEncoding("UTF-8");
        try {
            chain.doFilter(req, res);
        } catch (DomainException e) {
            int status = switch (e.kind()) {
                case INVALID -> 400;
                case NOT_FOUND -> 404;
                case CONFLICT -> 409;
            };
            clientError(req, res, status, e.getMessage());
        } catch (NoHandlerFoundException e) {
            clientError(req, res, 404, "Маршрут не знайдено");
        } catch (HttpProblem e) {
            clientError(req, res, e.status(), e.getMessage());
        } catch (RuntimeException | ServletException e) {
            if (res.isCommitted()) throw e;
            LOG.error("HTTP 500 {} {}", req.getMethod(), req.getRequestURI(), e);
            writeError(res, 500, "Внутрішня помилка сервера");
        }
    }

    private static void clientError(HttpServletRequest req, HttpServletResponse res, int status, String message)
            throws IOException {
        LOG.warn("HTTP {} {} {}", status, req.getMethod(), req.getRequestURI());
        writeError(res, status, message);
    }

    private static void writeError(HttpServletResponse res, int status, String message) throws IOException {
        res.resetBuffer();
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        JSON.writeValue(res.getOutputStream(), Map.of("error", Map.of("status", status, "message", message)));
    }
}