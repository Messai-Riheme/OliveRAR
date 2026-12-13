package com.cooperative.olive.service;

import com.cooperative.olive.dao.UserRepository;
import com.cooperative.olive.entity.ActiviteType;
import com.cooperative.olive.entity.Ouvrier;
import com.cooperative.olive.entity.Role;
import com.cooperative.olive.entity.User;
import com.cooperative.olive.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

@Service
@Scope(ConfigurableBeanFactory.SCOPE_SINGLETON)
@RequiredArgsConstructor
public class UserManagementService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MongoTemplate mongoTemplate;
    private final ActiviteService activiteService;

    public List<User> getAllManagedUsers() {
        return userRepository.findByRoleNot(Role.RESPONSABLE_COOPERATIVE);
    }

    public Page<User> getManagedUsersPage(int page, int size) {
        return getManagedUsersPage(page, size, null, null);
    }

    public Page<User> getManagedUsersPage(int page, int size, String name, Role role) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 6 : Math.min(size, 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by("nom").ascending());

        Criteria criteria;
        if (role != null) {
            criteria = Criteria.where("role").is(role.name());
        } else {
            criteria = Criteria.where("role").ne(Role.RESPONSABLE_COOPERATIVE.name());
        }

        if (name != null && !name.isBlank()) {
            String regex = ".*" + Pattern.quote(name.trim()) + ".*";
            Criteria nameCriteria = new Criteria().orOperator(
                    Criteria.where("nom").regex(regex, "i"),
                    Criteria.where("prenom").regex(regex, "i")
            );
            criteria = new Criteria().andOperator(criteria, nameCriteria);
        }

        Query query = new Query(criteria).with(pageable);
        List<User> users = mongoTemplate.find(query, User.class);
        Query countQuery = new Query(criteria);
        long total = mongoTemplate.count(countQuery, User.class);

        return PageableExecutionUtils.getPage(users, pageable, () -> total);
    }

    public User getUserById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable"));
    }

    public User createUser(User user) {
        // --- Required field presence check (fast-fail with clear message) ---
        if (user.getNom() == null || user.getNom().isBlank()) {
            throw new BusinessException("Le nom est obligatoire.");
        }
        if (user.getPrenom() == null || user.getPrenom().isBlank()) {
            throw new BusinessException("Le prenom est obligatoire.");
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new BusinessException("L'email est obligatoire.");
        }
        if (user.getPhoneNumber() == null || user.getPhoneNumber().isBlank()) {
            throw new BusinessException("Le numero de telephone est obligatoire.");
        }
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new BusinessException("Le mot de passe est obligatoire.");
        }
        if (user.getRole() == null) {
            throw new BusinessException("Le role est obligatoire.");
        }

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new BusinessException("Cet email est deja utilise par un autre compte.");
        }

        validateProfileFields(user);
        validatePhoneNumber(user.getPhoneNumber());
        validatePassword(user.getPassword());

        if (user.getRole() == Role.RESPONSABLE_COOPERATIVE) {
            throw new BusinessException("Action non autorisee.");
        }

        user.setId(null);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        
        User savedUser;
        if (user.getRole() == Role.OUVRIER) {
            Ouvrier ouvrier = new Ouvrier();
            ouvrier.setNom(user.getNom());
            ouvrier.setPrenom(user.getPrenom());
            ouvrier.setEmail(user.getEmail());
            ouvrier.setPhoneNumber(user.getPhoneNumber());
            ouvrier.setRole(user.getRole());
            ouvrier.setPassword(user.getPassword());
            ouvrier.setImageUrl(user.getImageUrl());
            savedUser = userRepository.save(ouvrier);
        } else {
            savedUser = userRepository.save(user);
        }

        activiteService.enregistrerPourUtilisateurCourant(
                ActiviteType.USER_CREE, "USER",
                "Utilisateur \"" + savedUser.getNom() + " " + savedUser.getPrenom() + "\" créé avec le rôle " + savedUser.getRole(),
                savedUser.getId(), savedUser.getNom() + " " + savedUser.getPrenom(),
                java.util.Map.of("role", savedUser.getRole().name(), "email", savedUser.getEmail()));

        return savedUser;
    }

    public User updateUser(String id, User userDetails) {
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable"));

        if (userRepository.existsByEmailAndIdNot(userDetails.getEmail(), id)) {
            throw new BusinessException("Cet email est deja utilise par un autre compte.");
        }

        validateProfileFields(userDetails);
        validatePhoneNumber(userDetails.getPhoneNumber());

        existingUser.setNom(userDetails.getNom());
        existingUser.setPrenom(userDetails.getPrenom());
        existingUser.setEmail(userDetails.getEmail());
        existingUser.setPhoneNumber(userDetails.getPhoneNumber());
        existingUser.setRole(userDetails.getRole());

        String newPassword = userDetails.getPassword();
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            validatePassword(newPassword);
            existingUser.setPassword(passwordEncoder.encode(newPassword));
        }

        User savedUser;
        if (userDetails.getRole() == Role.OUVRIER && !(existingUser instanceof Ouvrier)) {
            // Need to convert existing User to Ouvrier
            Ouvrier ouvrier = new Ouvrier();
            ouvrier.setId(existingUser.getId());
            ouvrier.setNom(existingUser.getNom());
            ouvrier.setPrenom(existingUser.getPrenom());
            ouvrier.setEmail(existingUser.getEmail());
            ouvrier.setPhoneNumber(existingUser.getPhoneNumber());
            ouvrier.setRole(existingUser.getRole());
            ouvrier.setPassword(existingUser.getPassword());
            ouvrier.setImageUrl(existingUser.getImageUrl());
            userRepository.deleteById(existingUser.getId());
            savedUser = userRepository.save(ouvrier);
        } else {
            savedUser = userRepository.save(existingUser);
        }

        activiteService.enregistrerPourUtilisateurCourant(
                ActiviteType.USER_MODIFIE, "USER",
                "Profil utilisateur \"" + savedUser.getNom() + " " + savedUser.getPrenom() + "\" modifié.",
                savedUser.getId(), savedUser.getNom() + " " + savedUser.getPrenom(),
                java.util.Map.of("role", savedUser.getRole().name(), "email", savedUser.getEmail()));

        return savedUser;
    }

    public User updateProfile(String id, User userDetails) {
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable"));

        if (userRepository.existsByEmailAndIdNot(userDetails.getEmail(), id)) {
            throw new BusinessException("Cet email est deja utilise par un autre compte.");
        }

        validateProfileFields(userDetails);
        validatePhoneNumber(userDetails.getPhoneNumber());

        existingUser.setNom(userDetails.getNom());
        existingUser.setPrenom(userDetails.getPrenom());
        existingUser.setEmail(userDetails.getEmail());
        existingUser.setPhoneNumber(userDetails.getPhoneNumber());

        return userRepository.save(existingUser);
    }

    public User updateProfileImage(String id, String imageUrl) {
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable"));

        existingUser.setImageUrl(imageUrl);
        return userRepository.save(existingUser);
    }

    public List<User> getUsersByRole(Role role) {
        return userRepository.findByRole(role);
    }

    public List<User> getUsersByRoleAndDisponibilite(Role role, String disponibilite) {
        Query query = new Query();
        query.addCriteria(Criteria.where("role").is(role.name()));
        query.addCriteria(Criteria.where("disponibilite").is(disponibilite));
        return mongoTemplate.find(query, User.class);
    }

    public void deleteUser(String id) {
        User existing = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable"));

        if (existing.getRole() == Role.RESPONSABLE_COOPERATIVE) {
            throw new BusinessException("Suppression non autorisee");
        }

        userRepository.deleteById(id);

        activiteService.enregistrerPourUtilisateurCourant(
                ActiviteType.USER_SUPPRIME, "USER",
                "Utilisateur \"" + existing.getNom() + " " + existing.getPrenom() + "\" supprimé.",
                existing.getId(), existing.getNom() + " " + existing.getPrenom(),
                java.util.Map.of("role", existing.getRole().name(), "email", existing.getEmail()));
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new BusinessException("Le mot de passe doit contenir au moins 8 caracteres");
        }

        if (!password.matches(".*[0-9].*")
                || !password.matches(".*[A-Z].*")
                || !password.matches(".*[a-z].*")
                || !password.matches(".*[@#$%^&+=!*?].*")) {
            throw new BusinessException(
                    "Le mot de passe doit contenir une majuscule, une minuscule, un chiffre et un caractere special."
            );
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

    private void validateProfileFields(User user) {
        if (user.getPrenom() == null || user.getPrenom().isBlank()) {
            throw new BusinessException("Le prenom est obligatoire.");
        }

        if (user.getNom() == null || user.getNom().isBlank()) {
            throw new BusinessException("Le nom est obligatoire.");
        }

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new BusinessException("L email est obligatoire.");
        }

        if (!user.getEmail().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new BusinessException("Le format de l email est invalide.");
        }
    }
}
