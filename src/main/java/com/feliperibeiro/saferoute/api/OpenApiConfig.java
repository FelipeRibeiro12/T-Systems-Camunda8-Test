package com.feliperibeiro.saferoute.api;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI saferouteOpenApi() {
        return new OpenAPI().info(new Info()
                .title("SafeRoute on Camunda 8")
                .version("0.1.0")
                .description("Receives temperature readings from refrigerated trucks. "
                        + "Each reading starts one instance of the sensor-alert-process."));
    }
}
