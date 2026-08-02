package com.pixplatform.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pixOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PIX Platform API")
                        .description(
                                "API de aceite assíncrono e consulta de status de transações PIX. "
                                        + "O POST retorna rapidamente com status PROCESSING; "
                                        + "o resultado final é obtido via GET."
                        )
                        .version("1.0.0"));
    }
}
