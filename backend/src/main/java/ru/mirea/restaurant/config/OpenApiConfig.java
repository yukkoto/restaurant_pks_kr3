package ru.mirea.restaurant.config;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(security={@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="bearerAuth")}, info = @Info(title="Ресторан — REST API", version="3.0", description="Заказы, клиенты, роли и аналитика"))
@SecurityScheme(name="bearerAuth", type=SecuritySchemeType.HTTP, scheme="bearer", bearerFormat="JWT")
public class OpenApiConfig { }
