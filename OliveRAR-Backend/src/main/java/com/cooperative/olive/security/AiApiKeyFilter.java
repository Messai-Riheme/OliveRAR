package com.cooperative.olive.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Protège /api/ai/** (appelé par n8n) par une clé d'API partagée envoyée dans l'en-tête X-API-KEY.
 * Si aucune clé n'est configurée (app.ai.api-key / variable AI_API_KEY), l'accès est refusé.
 */
@Component
public class AiApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-API-KEY";

    @Value("${app.ai.api-key:}")
    private String expectedKey;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/ai/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String provided = request.getHeader(HEADER);
        if (!StringUtils.hasText(expectedKey) || !StringUtils.hasText(provided)
                || !MessageDigest.isEqual(
                        expectedKey.getBytes(StandardCharsets.UTF_8),
                        provided.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"success\":false,\"message\":\"Clé d'API invalide ou manquante.\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
