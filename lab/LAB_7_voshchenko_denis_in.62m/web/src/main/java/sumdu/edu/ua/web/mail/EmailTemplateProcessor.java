package sumdu.edu.ua.web.mail;

import freemarker.template.Configuration;
import freemarker.template.TemplateException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.StringWriter;
import java.util.Map;

@Component
public class EmailTemplateProcessor {
    private final Configuration config;

    public EmailTemplateProcessor(@Qualifier("emailFreemarkerConfiguration") Configuration config) {
        this.config = config;
    }

    public String processTemplate(String name, Map<String, ?> model) {
        var output = new StringWriter();
        try {
            config.getTemplate(name).process(model, output);
            return output.toString();
        } catch (IOException | TemplateException e) {
            throw new IllegalStateException("Cannot render email template " + name, e);
        }
    }
}