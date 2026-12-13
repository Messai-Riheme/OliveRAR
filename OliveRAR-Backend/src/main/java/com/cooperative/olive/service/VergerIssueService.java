package com.cooperative.olive.service;

import com.cooperative.olive.dao.VergerIssueRepository;
import com.cooperative.olive.dao.VergerRepository;
import com.cooperative.olive.entity.ActiviteType;
import com.cooperative.olive.entity.Role;
import com.cooperative.olive.entity.Verger;
import com.cooperative.olive.entity.VergerIssue;
import com.cooperative.olive.exception.BusinessException;
import com.cooperative.olive.exception.ResourceNotFoundException;
import com.cooperative.olive.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VergerIssueService {

    private final VergerIssueRepository vergerIssueRepository;
    private final VergerRepository vergerRepository;
    private final CurrentUserService currentUserService;
    private final ActiviteService activiteService;

    /** All issues (with optional filters) — for managers. */
    public List<VergerIssue> getAll(String vergerId, String statut, String type, String gravite, String description) {
        return vergerIssueRepository.findByDeletedFalse().stream()
                .filter(i -> vergerId == null || i.getVergerId().equals(vergerId))
                .filter(i -> statut == null || i.getStatut().equals(statut))
                .filter(i -> type == null || i.getType().equals(type))
                .filter(i -> gravite == null || i.getGravite().equals(gravite))
                .filter(i -> description == null || i.getDescription().toLowerCase().contains(description.toLowerCase()))
                .collect(Collectors.toList());
    }

    /** Issues reported by the current authenticated user. */
    public List<VergerIssue> getMine() {
        String currentUserId = currentUserService.getRequiredCurrentUser().getId();
        return vergerIssueRepository
                .findBySignaleParAndDeletedFalseOrderByDateSignalementDesc(currentUserId);
    }

    /** All issues for a specific verger (owner or manager access). */
    public List<VergerIssue> getByVerger(String vergerId) {
        Verger verger = vergerRepository.findById(vergerId)
                .orElseThrow(() -> new ResourceNotFoundException("Verger introuvable."));
        currentUserService.requireOwnerOrRole(
                verger.getAgriculteurId(),
                Role.RESPONSABLE_COOPERATIVE,
                Role.RESPONSABLE_LOGISTIQUE);
        return vergerIssueRepository.findByVergerIdAndDeletedFalse(vergerId);
    }

    public VergerIssue getById(String id) {
        return vergerIssueRepository.findById(id)
                .filter(i -> !i.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Signalement non trouvé."));
    }

    public VergerIssue create(VergerIssue issue) {
        Verger verger = vergerRepository.findById(issue.getVergerId())
                .orElseThrow(() -> new BusinessException("Le verger spécifié n'existe pas."));

        var currentUser = currentUserService.getRequiredCurrentUser();
        currentUserService.requireOwnerOrRole(
                verger.getAgriculteurId(),
                Role.RESPONSABLE_COOPERATIVE,
                Role.RESPONSABLE_CHEF_RECOLTE);

        LocalDateTime now = LocalDateTime.now();
        issue.setStatut("SIGNALE");
        issue.setDateSignalement(now);
        issue.setUpdatedAt(now);
        issue.setSignalePar(currentUser.getId());
        issue.setHistorique(new ArrayList<>());
        issue.setDeleted(false);

        issue.getHistorique().add(VergerIssue.HistoriqueIssue.builder()
                .date(now)
                .action("CRÉATION")
                .nouveauStatut("SIGNALE")
                .userId(currentUser.getId())
                .build());

        VergerIssue saved = vergerIssueRepository.save(issue);

        activiteService.enregistrerPourUtilisateurCourant(
                ActiviteType.ALERTE_CREEE, "ALERTE",
                "Signalement créé pour le verger \"" + verger.getNom() + "\".",
                saved.getId(), "Signalement " + saved.getType(),
                Map.of("verger", verger.getNom(), "type", saved.getType(), "gravite", saved.getGravite()));

        return saved;
    }

    public VergerIssue update(String id, VergerIssue updated) {
        VergerIssue existing = getById(id);
        var currentUser = currentUserService.getRequiredCurrentUser();

        boolean isManager = currentUser.getRole() == Role.RESPONSABLE_COOPERATIVE
                || currentUser.getRole() == Role.RESPONSABLE_LOGISTIQUE
                || currentUser.getRole() == Role.RESPONSABLE_CHEF_RECOLTE;

        if (!isManager && !existing.getSignalePar().equals(currentUser.getId())) {
            throw new BusinessException("Vous n'êtes pas autorisé à modifier ce signalement.");
        }

        LocalDateTime now = LocalDateTime.now();

        if (!existing.getStatut().equals(updated.getStatut())) {
            if (!isManager) {
                throw new BusinessException("Seul un responsable peut changer le statut d'un signalement.");
            }

            validateTransition(existing.getStatut(), updated.getStatut());

            existing.getHistorique().add(VergerIssue.HistoriqueIssue.builder()
                    .date(now)
                    .action("CHANGEMENT_STATUT")
                    .ancienStatut(existing.getStatut())
                    .nouveauStatut(updated.getStatut())
                    .userId(currentUser.getId())
                    .build());

            existing.setStatut(updated.getStatut());

            activiteService.enregistrerPourUtilisateurCourant(
                    ActiviteType.ALERTE_STATUT_CHANGE, "ALERTE",
                    "Statut du signalement changé vers : " + updated.getStatut(),
                    existing.getId(), "Signalement " + existing.getType(),
                    Map.of("nouveauStatut", updated.getStatut()));
        }

        existing.setDescription(updated.getDescription());
        existing.setType(updated.getType());
        existing.setGravite(updated.getGravite());
        existing.setNotes(updated.getNotes());
        if (updated.getPhotos() != null) {
            existing.setPhotos(updated.getPhotos());
        }
        if (updated.getLatitude() != null) existing.setLatitude(updated.getLatitude());
        if (updated.getLongitude() != null) existing.setLongitude(updated.getLongitude());
        existing.setUpdatedAt(now);

        return vergerIssueRepository.save(existing);
    }

    public void delete(String id) {
        VergerIssue existing = getById(id);
        var currentUser = currentUserService.getRequiredCurrentUser();

        boolean isManager = currentUser.getRole() == Role.RESPONSABLE_COOPERATIVE
                || currentUser.getRole() == Role.RESPONSABLE_LOGISTIQUE;

        if (!isManager && !existing.getSignalePar().equals(currentUser.getId())) {
            throw new BusinessException("Vous n'êtes pas autorisé à supprimer ce signalement.");
        }

        existing.setDeleted(true);
        existing.setUpdatedAt(LocalDateTime.now());
        vergerIssueRepository.save(existing);
    }

    private void validateTransition(String oldStatut, String newStatut) {
        if (oldStatut.equals("SIGNALE") && !newStatut.equals("EN_COURS") && !newStatut.equals("RESOLU")) {
            throw new BusinessException("Transition invalide depuis SIGNALE.");
        }
        if (oldStatut.equals("EN_COURS") && !newStatut.equals("RESOLU") && !newStatut.equals("SIGNALE")) {
            throw new BusinessException("Transition invalide depuis EN_COURS.");
        }
        if (oldStatut.equals("RESOLU") && !newStatut.equals("EN_COURS")) {
            throw new BusinessException("Un signalement RÉSOLU ne peut être que réouvert en EN_COURS.");
        }
    }
}
