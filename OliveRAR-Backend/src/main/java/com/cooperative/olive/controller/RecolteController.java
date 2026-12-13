package com.cooperative.olive.controller;

import com.cooperative.olive.entity.Recolte;
import com.cooperative.olive.service.RecolteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/recoltes")
@RequiredArgsConstructor
public class RecolteController {

    private final RecolteService recolteService;

    @PostMapping
    @PreAuthorize("hasRole('RESPONSABLE_CHEF_RECOLTE')")
    public ResponseEntity<Recolte> saveRecolte(@RequestBody Recolte recolte) {
        return ResponseEntity.ok(recolteService.save(recolte));
    }

    @GetMapping("/collecte/{collecteId}")
    public ResponseEntity<Recolte> getByCollecteId(@PathVariable String collecteId) {
        return recolteService.findOptionalByCollecteId(collecteId)
                .map(ResponseEntity::ok)/**Si la récolte existe :retourner HTTP 200 OK avec les données. */
                .orElse(ResponseEntity.noContent().build());/**Si aucune récolte trouvée → 204 No Content */
    }

    @GetMapping("/tournee/{tourId}")/**Récupération de la récolte agrégée par tourée */
    public ResponseEntity<Recolte> getAggregatedByTourId(@PathVariable String tourId) {
        return ResponseEntity.ok(recolteService.getAggregatedRecolteByTour(tourId));
    }

    @GetMapping("/tour/{tourId}/report")/**Génération et téléchargement du rapport PDF */
    public ResponseEntity<byte[]> getReport(@PathVariable String tourId) throws IOException {
        byte[] contents = recolteService.generateReportPdf(tourId);/**Transmission de l’ID de la tournée au service pour générer le rapport.Puis retourne son contenu sous forme de tableau de bytes. */
        
        HttpHeaders headers = new HttpHeaders();/**En-tête HTTP pour spécifier le type de contenu. Permet de configurer les informations du fichier.*/
        headers.setContentType(MediaType.APPLICATION_PDF);/**Définit le type PDF */
        String filename = "rapport_recolte_" + tourId + ".pdf";/**Construction du nom du fichier. */
        headers.setContentDispositionFormData("attachment", filename);/**Force le navigateur à télécharger le fichier. */
        headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");/**Contrôle la mise en cache */
        
        return new ResponseEntity<>(contents, headers, HttpStatus.OK);/**Retourne la réponse complète avec le contenu, les en-têtes et le statut OK */
    }
}
