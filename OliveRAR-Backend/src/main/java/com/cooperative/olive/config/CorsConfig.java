package com.cooperative.olive.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
/** CORS (Cross-Origin Resource Sharing)    CORS permet de contrôler :Qui peut appeler ton API depuis un autre domaine*/
public class CorsConfig implements WebMvcConfigurer {

    /** Origines autorisées, séparées par des virgules (app.cors.allowed-origins / CORS_ALLOWED_ORIGINS). */
    @org.springframework.beans.factory.annotation.Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String[] allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") /** Autorisation de toutes les routes */
                .allowedOrigins(allowedOrigins) /** Autorise uniquement ton frontend Angular */
                .allowedMethods("GET", "POST", "PUT","PATCH", "DELETE", "OPTIONS");
    }
}
/** 🚫 Si CORS n’existait pas ---->>>>>> frontend Angular serait bloqué avec une erreu CORS policy blocked request*/