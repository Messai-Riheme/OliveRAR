package com.cooperative.olive.entity;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "verger_issues")
public class VergerIssue {
    @Id
    private String id;

    @NotBlank(message = "Le vergerId est obligatoire.")
    private String vergerId;

    @NotBlank(message = "Le type de problème est obligatoire.")
    private String type; // MALADIE, IRRIGATION, RAVAGEUR, METEO, AUTRE

    @NotBlank(message = "La description est obligatoire.")
    private String description;

    @NotBlank(message = "La gravité est obligatoire.")
    private String gravite; // FAIBLE, MOYENNE, CRITIQUE

    @NotBlank(message = "Le statut est obligatoire.")
    private String statut; // SIGNALE, EN_COURS, RESOLU

    private LocalDateTime dateSignalement;
    private LocalDateTime updatedAt;
    private String signalePar; // userId(agriculteur)
    private List<String> photos = new ArrayList<>();
    private String notes;

    // GPS coordinates (migrated from Signalement)
    @DecimalMin(value = "-90.0", message = "La latitude doit être supérieure ou égale à -90.")
    @DecimalMax(value = "90.0", message = "La latitude doit être inférieure ou égale à 90.")
    private Double latitude;

    @DecimalMin(value = "-180.0", message = "La longitude doit être supérieure ou égale à -180.")
    @DecimalMax(value = "180.0", message = "La longitude doit être inférieure ou égale à 180.")
    private Double longitude;

    private List<HistoriqueIssue> historique = new ArrayList<>();

    private boolean deleted = false;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HistoriqueIssue {
        private LocalDateTime date;
        private String action;
        private String ancienStatut;
        private String nouveauStatut;
        private String userId;
    }
}
