package com.cooperative.olive.service;

import com.cooperative.olive.dao.UserRepository;
import com.cooperative.olive.entity.Role;
import com.cooperative.olive.entity.User;
import com.cooperative.olive.exception.BusinessException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
@Scope(ConfigurableBeanFactory.SCOPE_SINGLETON)
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.security.jwt.secret:olive-rar-development-secret-key-change-me-before-production-2026-secure}")
    private String jwtSecret;

    /** Durée de validité du JWT en millisecondes (24 h par défaut). */
    @Value("${app.security.jwt.expiration-ms:86400000}")
    private long jwtExpirationMs;

    public User login(User loginUser) {
        log.info("Login attempt for email: {}", loginUser.getEmail());

        User user = userRepository.findByEmail(loginUser.getEmail());

        if (user == null) {
            log.warn("Login failed: User not found - {}", loginUser.getEmail());
            throw new BusinessException("Email ou mot de passe incorrect");
        }

        if (passwordEncoder.matches(loginUser.getPassword(), user.getPassword())) {
            log.info("Successful login for email: {}", loginUser.getEmail());
            return user;
        }

        log.warn("Login failed: Incorrect password - {}", loginUser.getEmail());
        throw new BusinessException("Email ou mot de passe incorrect");
    }

    public String generateToken(User user) {
        long now = System.currentTimeMillis();
        String token = Jwts.builder()
                .setSubject(user.getEmail())
                .claim("role", user.getRole().name())
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + jwtExpirationMs))
                .signWith(getJwtKey(), SignatureAlgorithm.HS512)
                .compact();

        log.info("JWT generated for user {}", user.getEmail());
        return token;
    }

    public String extractEmail(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getJwtKey())
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public boolean isTokenValid(String token) {
        try {
            String email = extractEmail(token);
            return StringUtils.hasText(email);
        } catch (Exception e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    public void createPasswordResetToken(String email) {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            // Réponse identique que l'email existe ou non : on ne révèle pas les comptes existants.
            log.info("Password reset requested for unknown email");
            return;
        }

        String token = UUID.randomUUID().toString();
        user.setResetToken(token);
        user.setResetTokenExpiry(Instant.now().plus(15, ChronoUnit.MINUTES));
        userRepository.save(user);
        emailService.sendPasswordResetEmail(email, token);

        log.info("Password reset token generated and email sent for user: {}", email);
    }

    public boolean isPasswordResetTokenValid(String token) {
        User user = userRepository.findByResetToken(token);
        if (user == null || user.getResetTokenExpiry() == null) {
            return false;
        }

        if (user.getResetTokenExpiry().isBefore(Instant.now())) {
            user.setResetToken(null);
            user.setResetTokenExpiry(null);
            userRepository.save(user);
            return false;
        }

        return true;
    }

    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findByResetToken(token);
        if (user == null || user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(Instant.now())) {
            throw new BusinessException("Token invalide ou expire");
        }

        validatePassword(newPassword);
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);

        log.info("Password reset successful for user: {}", user.getEmail());
    }

    public User register(User user) {
        log.info("Registration attempt for email: {}", user.getEmail());

        validatePassword(user.getPassword());
        validatePhoneNumber(user.getPhoneNumber());

        if (userRepository.findByEmail(user.getEmail()) != null) {
            log.warn("Registration failed: User already exists - {}", user.getEmail());
            throw new BusinessException("L'utilisateur existe deja avec cet email");
        }

        // Inscription publique : toujours AGRICULTEUR. Les autres rôles sont créés
        // uniquement par le responsable coopérative via /api/users.
        user.setId(null);
        user.setRole(Role.AGRICULTEUR);
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        User savedUser = userRepository.save(user);
        log.info("Successful registration for user: {}", user.getEmail());

        return savedUser;
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new BusinessException("Le mot de passe doit contenir au moins 8 caracteres");
        }

        if (!password.matches(".*[0-9].*")) {
            throw new BusinessException("Le mot de passe doit contenir au moins un chiffre");
        }

        if (!password.matches(".*[A-Z].*")) {
            throw new BusinessException("Le mot de passe doit contenir au moins une lettre majuscule");
        }

        if (!password.matches(".*[a-z].*")) {
            throw new BusinessException("Le mot de passe doit contenir au moins une lettre minuscule");
        }

        if (!password.matches(".*[@#$%^&+=!*?].*")) {
            throw new BusinessException("Le mot de passe doit contenir au moins un caractere special (@#$%^&+=!*?)");
        }
    }

    private void validatePhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new BusinessException("Le numero de telephone est obligatoire.");
        }

        if (!phoneNumber.matches("\\d{8}")) {
            throw new BusinessException("Le numero de telephone doit contenir exactement 8 chiffres.");
        }
    }

    private static final String DEV_JWT_SECRET =
            "olive-rar-development-secret-key-change-me-before-production-2026-secure";

    private SecretKey getJwtKey() {
        // Une variable JWT_SECRET vide dans le .env donnerait une clé de 0 bit : on retombe sur la clé de dev.
        String secret = StringUtils.hasText(jwtSecret) ? jwtSecret : DEV_JWT_SECRET;
        if (secret.getBytes(StandardCharsets.UTF_8).length < 64) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins 64 caractères (HS512).");
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
