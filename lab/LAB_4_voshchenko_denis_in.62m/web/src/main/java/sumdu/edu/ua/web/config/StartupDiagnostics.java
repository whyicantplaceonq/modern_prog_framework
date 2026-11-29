package sumdu.edu.ua.web.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import sumdu.edu.ua.core.service.CatalogService;

import java.time.Clock;

@Component
public class StartupDiagnostics {
    private static final Logger LOG = LoggerFactory.getLogger(StartupDiagnostics.class);

    @Autowired private Clock clock;
    @Autowired private CatalogService catalog;

    @EventListener(ApplicationReadyEvent.class)
    public void ready() {
        LOG.info("Catalog ready: books={}, zone={}", catalog.list("", 0, 1, null).total(), clock.getZone());
    }
}