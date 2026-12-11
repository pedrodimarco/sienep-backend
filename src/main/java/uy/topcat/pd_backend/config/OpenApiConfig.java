package uy.topcat.pd_backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI pdBackendOpenAPI() {
    return new OpenAPI()
        .info(new Info()
            .title("PD Backend API")
            .description("API REST del proyecto académico SIENEP - Grupo 2")
            .version("v1")
            .contact(new Contact()
                .name("TopCat - Grupo 2")))
        .addSecurityItem(new SecurityRequirement().addList("BearerAuth"))
        .components(new Components()
            .addSecuritySchemes("BearerAuth", new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Obtener el JWT con POST /api/auth/v1/login y pegar solo su valor en Authorize, "
                    + "sin el prefijo Bearer. Después de cambiar la contraseña se requiere un nuevo login.")));
  }
}
