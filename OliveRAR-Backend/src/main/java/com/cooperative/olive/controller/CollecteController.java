package com.cooperative.olive.controller;

import org.springframework.security.access.prepost.PreAuthorize;

import com.cooperative.olive.entity.Collecte;
import com.cooperative.olive.service.CollecteService;
import com.cooperative.olive.util.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.cooperative.olive.security.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/collectes")
@RequiredArgsConstructor
public class CollecteController {

    private final CollecteService collecteService;
    private final CurrentUserService currentUserService;

    @GetMapping("/my-collectes")
    public ApiResponse<List<Map<String, Object>>> getMyCollectes() {
        String chefId = currentUserService.getRequiredCurrentUser().getId();
        return ApiResponse.success("Vos collectes ont été récupérées.", collecteService.getByChef(chefId));
    }

    @GetMapping
    public PaginatedResponse<Map<String, Object>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) String chefRecolteId,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) Boolean hasResources
    ) {
        return collecteService.getAllPaginated(page, size, chefRecolteId, statut, hasResources);
    }

    @GetMapping("/calendar")
    public ApiResponse<List<Map<String, Object>>> getCalendar() {
        return ApiResponse.success("Calendrier des collectes récupéré avec succès.", collecteService.getAllForCalendar());
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getById(@PathVariable String id) {
        return ApiResponse.success("Collecte récupérée avec succès.", collecteService.getById(id));
    }

    @PreAuthorize("hasRole('RESPONSABLE_COOPERATIVE')")
    @PostMapping
    public ApiResponse<Collecte> create(@Valid @RequestBody Collecte collecte) {
        return ApiResponse.success("Collecte créée avec succès.", collecteService.create(collecte));
    }

    @PreAuthorize("hasAnyRole('RESPONSABLE_COOPERATIVE','RESPONSABLE_LOGISTIQUE','RESPONSABLE_CHEF_RECOLTE')")
    @PutMapping("/{id}")
    public ApiResponse<Collecte> update(@PathVariable String id, @Valid @RequestBody Collecte collecte) {
        return ApiResponse.success("Collecte mise à jour avec succès.", collecteService.update(id, collecte));
    }

    @PreAuthorize("hasRole('RESPONSABLE_COOPERATIVE')")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        collecteService.delete(id);
        return ApiResponse.success("Collecte supprimée avec succès.");
    }
}
