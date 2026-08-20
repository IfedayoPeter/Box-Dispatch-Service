package com.example.boxservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI boxServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Box Dispatch Service API")
                        .version("1.0.0")
                        .description("""
                                REST API for managing boxes that carry and deliver small \
                                items to remote locations.

                                Two rules govern loading:
                                * a box can never be loaded beyond its weight limit;
                                * a box below 25% battery cannot enter LOADING.

                                Ten boxes are preloaded on startup. BOX-0005 sits at 15% \
                                battery and BOX-0004 is full, so both rejection paths can \
                                be exercised immediately."""))
                .servers(List.of(new Server()
                        .url("http://localhost:8080")
                        .description("Local development server")));
    }
}
