package com.cooperative.olive.config;

import com.cooperative.olive.security.AiApiKeyFilter;
import com.cooperative.olive.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity /** Active la sécurité Spring Security.*/
@EnableMethodSecurity /** Permet d'utiliser directement dans controllers ou services @PreAuthorize("hasRole('.....')")*/
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter; /** Filtre personnalisé qui vérifie le token JWT à chaque requête. */

    private final AiApiKeyFilter aiApiKeyFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, AiApiKeyFilter aiApiKeyFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.aiApiKeyFilter = aiApiKeyFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors(Customizer.withDefaults())/** Autorise les requêtes frontend (Angular). */
            .csrf(csrf -> csrf.disable()) /** Pas besoin de session classique */
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))/**session stateless Le backend ne garde aucune session utilisateur
         Tout passe par JWT. */
            .exceptionHandling(e -> e.authenticationEntryPoint(
                new org.springframework.security.web.authentication.HttpStatusEntryPoint(org.springframework.http.HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> auth
                // Routes publiques : auth. /api/ai/** est protégé par AiApiKeyFilter (en-tête X-API-KEY) pour n8n
                .requestMatchers("/api/auth/**", "/api/ai/**", "/error").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                .anyRequest().authenticated())
            .addFilterBefore(aiApiKeyFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);/** Avant Spring Security :

         vérifie le token JWT
         charge l’utilisateur
         valide les rôles */
        return http.build();
    }
}
