package com.cooperative.olive.service;

import com.cooperative.olive.dao.UserRepository;
import com.cooperative.olive.entity.Role;
import com.cooperative.olive.entity.User;
import com.cooperative.olive.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String SECRET = "x".repeat(64);

    @Mock UserRepository userRepository;
    @Mock EmailService emailService;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, encoder, emailService);
        ReflectionTestUtils.setField(authService, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(authService, "jwtExpirationMs", 60_000L);
    }

    private User newUser(String email, String password, Role role) {
        User u = new User();
        u.setNom("Test");
        u.setPrenom("User");
        u.setEmail(email);
        u.setPhoneNumber("12345678");
        u.setPassword(password);
        u.setRole(role);
        return u;
    }

    @Test
    void register_forcesAgriculteurRole_evenIfClientAsksForCooperative() {
        when(userRepository.findByEmail("a@b.tn")).thenReturn(null);
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User saved = authService.register(newUser("a@b.tn", "Abcdef1!", Role.RESPONSABLE_COOPERATIVE));

        assertEquals(Role.AGRICULTEUR, saved.getRole());
        assertTrue(encoder.matches("Abcdef1!", saved.getPassword()), "le mot de passe doit être haché");
    }

    @Test
    void register_rejectsWeakPassword() {
        assertThrows(BusinessException.class,
                () -> authService.register(newUser("a@b.tn", "faible", Role.AGRICULTEUR)));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_rejectsDuplicateEmail() {
        when(userRepository.findByEmail("a@b.tn")).thenReturn(new User());
        assertThrows(BusinessException.class,
                () -> authService.register(newUser("a@b.tn", "Abcdef1!", Role.AGRICULTEUR)));
    }

    @Test
    void login_usesSameMessageForUnknownEmailAndWrongPassword() {
        when(userRepository.findByEmail("inconnu@b.tn")).thenReturn(null);
        User existing = newUser("ok@b.tn", encoder.encode("Abcdef1!"), Role.AGRICULTEUR);
        when(userRepository.findByEmail("ok@b.tn")).thenReturn(existing);

        BusinessException unknown = assertThrows(BusinessException.class,
                () -> authService.login(newUser("inconnu@b.tn", "Abcdef1!", null)));
        BusinessException wrongPwd = assertThrows(BusinessException.class,
                () -> authService.login(newUser("ok@b.tn", "Mauvais1!", null)));

        assertEquals(unknown.getMessage(), wrongPwd.getMessage());
    }

    @Test
    void login_succeedsWithCorrectPassword() {
        User existing = newUser("ok@b.tn", encoder.encode("Abcdef1!"), Role.AGRICULTEUR);
        when(userRepository.findByEmail("ok@b.tn")).thenReturn(existing);

        assertSame(existing, authService.login(newUser("ok@b.tn", "Abcdef1!", null)));
    }

    @Test
    void token_roundTrip_andRejectsTampering() {
        String token = authService.generateToken(newUser("ok@b.tn", "x", Role.OUVRIER));

        assertTrue(authService.isTokenValid(token));
        assertEquals("ok@b.tn", authService.extractEmail(token));
        assertFalse(authService.isTokenValid(token + "tampered"));
    }

    @Test
    void token_isRejectedOnceExpired() {
        ReflectionTestUtils.setField(authService, "jwtExpirationMs", -1_000L);
        String token = authService.generateToken(newUser("ok@b.tn", "x", Role.OUVRIER));
        assertFalse(authService.isTokenValid(token));
    }

    @Test
    void blankJwtSecret_fallsBackToDevKey_insteadOfFailing() {
        ReflectionTestUtils.setField(authService, "jwtSecret", "");
        String token = authService.generateToken(newUser("ok@b.tn", "x", Role.OUVRIER));
        assertTrue(authService.isTokenValid(token));
    }

    @Test
    void forgotPassword_doesNotRevealUnknownEmail() {
        when(userRepository.findByEmail("inconnu@b.tn")).thenReturn(null);
        assertDoesNotThrow(() -> authService.createPasswordResetToken("inconnu@b.tn"));
        verifyNoInteractions(emailService);
    }
}
