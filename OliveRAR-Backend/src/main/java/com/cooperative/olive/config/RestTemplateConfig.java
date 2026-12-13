package com.cooperative.olive.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
        /** une classe Spring utilisée pour :

         envoyer des requêtes HTTP
         appeler des APIs externes */
    }
}
