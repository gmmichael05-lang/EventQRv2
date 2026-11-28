package com.eventqr.core.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Served only when EVENTQR_API_DOCS=true (local runs and the contract export test). */
@Configuration
class OpenApiConfig {
    @Bean
    OpenAPI eventQrApi() {
        return new OpenAPI()
                .info(new Info().title("EventQR API").version("0.2.0")
                        .description("EventQR base plus the Milestone Verification Extension. Errors use "
                                + "{code, message, nextStep, fieldErrors}. See docs/api/README.md."))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
