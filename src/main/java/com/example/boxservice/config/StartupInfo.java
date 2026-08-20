package com.example.boxservice.config;

import java.awt.Desktop;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class StartupInfo {
    private static final Logger log = LoggerFactory.getLogger(StartupInfo.class);

    private final Environment environment;

    @Value("${app.open-browser:true}")
    private boolean openBrowser;

    public StartupInfo(Environment environment) {
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void announce() {
        String port = environment.getProperty("local.server.port",
                environment.getProperty("server.port", "8080"));
        String base = "http://localhost:" + port;
        String swaggerUi = base + environment.getProperty(
                "springdoc.swagger-ui.path", "/swagger-ui.html");

        log.info("""

                ------------------------------------------------------------
                  Box Dispatch Service is running

                  API          {}/api/boxes
                  Swagger UI   {}
                  API docs     {}/v3/api-docs
                  H2 console   {}{}
                ------------------------------------------------------------""",
                base, swaggerUi, base, base,
                environment.getProperty("spring.h2.console.path", "/h2-console"));

        if (openBrowser) {
            openInBrowser(swaggerUi);
        }
    }

    private void openInBrowser(String url) {
        try {
            // Spring Boot forces this true at startup; isHeadless() below still guards.
            System.setProperty("java.awt.headless", "false");

            if (java.awt.GraphicsEnvironment.isHeadless()) {
                log.debug("Headless environment: not opening a browser");
                return;
            }
            if (!Desktop.isDesktopSupported()
                    || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                log.debug("Desktop browse action unavailable: not opening a browser");
                return;
            }
            Desktop.getDesktop().browse(URI.create(url));
            log.info("Opened {} in your default browser (disable with --app.open-browser=false)",
                    url);
        } catch (Exception ex) {
            log.debug("Could not open a browser automatically: {}", ex.getMessage());
        }
    }
}
