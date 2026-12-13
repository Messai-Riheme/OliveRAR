package com.cooperative.olive.service;

import com.cooperative.olive.entity.*;
import com.cooperative.olive.exception.BusinessException;
import com.cooperative.olive.exception.ResourceNotFoundException;
import com.cooperative.olive.dao.RecolteRepository;
import com.cooperative.olive.dao.TourneeRepository;
import com.cooperative.olive.security.CurrentUserService;
import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Template;
import com.github.jknack.handlebars.io.ClassPathTemplateLoader;
import com.github.jknack.handlebars.io.TemplateLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.*;

@Service
@RequiredArgsConstructor
public class RecolteService {

    private final RecolteRepository recolteRepository;
    private final TourneeService tourneeService;
    private final TourneeRepository tourneeRepository;
    private final CollecteService collecteService;
    private final VergerService vergerService;
    private final CurrentUserService currentUserService;
    private final MongoTemplate mongoTemplate;

    public Recolte save(Recolte recolte) {
        User currentUser = currentUserService.getRequiredCurrentUser();
        if (currentUser.getRole() != Role.RESPONSABLE_CHEF_RECOLTE) {
            throw new BusinessException("Seul un chef de récolte peut enregistrer une récolte.");
        }

        if (recolte.getCollecteId() == null || recolte.getCollecteId().isEmpty()) {
            throw new BusinessException("L'ID de la collecte est obligatoire.");
        }

        // Vérification de l'existence de la collecte
        Map<String, Object> collecte = collecteService.getById(recolte.getCollecteId());
        
        // Gérer l'existant pour cette collecte
        if (recolte.getId() == null) {
            recolteRepository.findByCollecteId(recolte.getCollecteId()).ifPresent(existing -> {
                recolte.setId(existing.getId());
            });
        }

        recolte.setChefId(currentUser.getId());
        recolte.setDateEnregistrement(LocalDateTime.now());
        recolte.setVergerId((String) collecte.get("vergerId"));
        
        Recolte saved = recolteRepository.save(recolte);
        collecteService.markAsTerminee(saved.getCollecteId());
        return saved;
    }

    public Recolte getByCollecteId(String collecteId) {
        return recolteRepository.findByCollecteId(collecteId)
                .orElseThrow(() -> new ResourceNotFoundException("Récolte non trouvée pour cette collecte."));
    }

    public java.util.Optional<Recolte> findOptionalByCollecteId(String collecteId) {
        return recolteRepository.findByCollecteId(collecteId);
    }

    /**
     * Calcule la récolte agrégée (somme) pour une tournée entière.
     */
    public Recolte getAggregatedRecolteByTour(String tourId) {
        Tournee tournee = tourneeRepository.findById(tourId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournée introuvable."));

        if (tournee.getCollecteIds() == null || tournee.getCollecteIds().isEmpty()) {
            return new Recolte();
        }

        // Pipeline d'agrégation MongoDB
        Aggregation agg = newAggregation(
            match(Criteria.where("collecteId").in(tournee.getCollecteIds())),
            group()
                .sum("quantiteOliveKg").as("quantiteOliveKg")
                .push("attendance").as("attendance")
                .push("resourceChecks").as("resourceChecks")
                .push("notesGlobales").as("notesList")
        );

        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "recoltes", Map.class);
        Map<String, Object> data = results.getUniqueMappedResult();

        if (data == null) {
            return Recolte.builder()
                    .notesGlobales("Aucune récolte enregistrée pour cette tournée.")
                    .build();
        }

        // Reconstruction de l'objet Recolte agrégé
        List<List<Map<String, Object>>> rawAttendance = (List<List<Map<String, Object>>>) data.get("attendance");
        List<List<Map<String, Object>>> rawResources = (List<List<Map<String, Object>>>) data.get("resourceChecks");
        List<String> notesList = (List<String>) data.get("notesList");

        Recolte aggregated = new Recolte();
        aggregated.setQuantiteOliveKg((Double) data.get("quantiteOliveKg"));
        
        // Fusion des présences (en évitant les doublons par workerId)
        Map<String, Recolte.WorkerAttendance> mergedAttendance = new HashMap<>();
        if (rawAttendance != null) {
            rawAttendance.forEach(list -> list.forEach(item -> {
                String wid = (String) item.get("workerId");
                if (wid != null) {
                    Recolte.WorkerAttendance wa = Recolte.WorkerAttendance.builder()
                            .workerId(wid)
                            .workerName((String) item.get("workerName"))
                            .statut(AttendanceStatus.valueOf((String) item.get("statut")))
                            .build();
                    mergedAttendance.put(wid, wa);
                }
            }));
        }
        aggregated.setAttendance(new ArrayList<>(mergedAttendance.values()));

        // Concaténation des notes
        if (notesList != null) {
            aggregated.setNotesGlobales(notesList.stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining(" | ")));
        }

        return aggregated;
    }

    public String generateReportHtml(String tourId) throws IOException {
        Map<String, Object> tour = tourneeService.getById(tourId);
        Recolte recolte = getAggregatedRecolteByTour(tourId);
        User chef = currentUserService.getRequiredCurrentUser();

        // Prepare data for Handlebars
        Map<String, Object> context = new HashMap<>();
        context.put("tourCode", tour.get("name"));
        context.put("date", tour.get("datePrevue")); // tour.get("datePrevue") is already a string from enrichTournee
        context.put("chefNom", chef.getPrenom() + " " + chef.getNom());
        
        Map<String, Object> production = new HashMap<>();
        production.put("quantite", recolte.getQuantiteOliveKg());
        production.put("unite", "kg");
        context.put("production", production);

        List<Map<String, Object>> collectesList = new ArrayList<>();
        List<String> collecteIds = (List<String>) tour.get("collecteIds");

        if (collecteIds != null) {
            for (String cid : collecteIds) {
                Map<String, Object> cData = new HashMap<>();
                Map<String, Object> cInfo = (Map<String, Object>) collecteService.getById(cid);
                
                cData.put("vergerNom", cInfo.get("vergerNom"));
                cData.put("localisation", cInfo.get("localisation"));
                
                Optional<Recolte> recOpt = recolteRepository.findByCollecteId(cid);
                if (recOpt.isPresent()) {
                    Recolte r = recOpt.get();
                    cData.put("aRecolte", true);
                    cData.put("quantite", r.getQuantiteOliveKg());
                    
                    cData.put("presences", r.getAttendance().stream().map(a -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("nom", a.getWorkerName());
                        map.put("statut", a.getStatut().name());
                        map.put("heure", a.getHeurePointage() != null ? a.getHeurePointage().format(DateTimeFormatter.ofPattern("HH:mm")) : "-");
                        return map;
                    }).collect(Collectors.toList()));

                    cData.put("materiel", r.getResourceChecks().stream().map(rc -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("nom", rc.getLabel());
                        map.put("etat", rc.getStatutGlobal().name());
                        map.put("note", rc.getNoteIncident());
                        return map;
                    }).collect(Collectors.toList()));

                    cData.put("notes", r.getNotesGlobales());
                } else {
                    cData.put("aRecolte", false);
                }
                collectesList.add(cData);
            }
        }
        
        context.put("collectes", collectesList);

        // Handlebars compilation
        TemplateLoader loader = new ClassPathTemplateLoader("/templates", ".hbs");
        Handlebars handlebars = new Handlebars(loader);
        Template template = handlebars.compile("report");

        return template.apply(context);
    }

    public byte[] generateReportPdf(String tourId) throws IOException {
        String html = generateReportHtml(tourId);
        System.out.println("--- GENERATED HTML FOR PDF ---");
        System.out.println(html);
        System.out.println("-------------------------------");
        
        try (java.io.ByteArrayOutputStream os = new java.io.ByteArrayOutputStream()) {
            com.openhtmltopdf.pdfboxout.PdfRendererBuilder builder = new com.openhtmltopdf.pdfboxout.PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, "/");
            builder.toStream(os);
            builder.run();
            return os.toByteArray();
        } catch (Exception e) {
            e.printStackTrace(); // Log the full stack trace to the console
            throw new IOException("Erreur lors de la génération du PDF: " + e.getMessage(), e);
        }
    }
}
