
package com.educore.educore_api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI educoreOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("EduCore School Management API")
                        .version("1.0.0")
                        .description("""
                                EduCore is a multi-school management
                                platform designed to simplify school
                                administration, academic management,
                                student records and communication.
                                """)
                        .contact(new Contact()
                                .name("EduCore Development Team"))
                        .license(new License()
                                .name("Proprietary")
                                .url("https://educore.example.com")));
    }
}
