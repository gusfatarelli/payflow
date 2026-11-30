package br.com.fatarelli.payflow.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "PayFlow",
        version = "1.0",
        description = "Carteira digital: contas, depósitos e transferências com idempotência"))
public class OpenApiConfig {
}
