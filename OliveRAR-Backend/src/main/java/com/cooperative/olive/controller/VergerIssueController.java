package com.cooperative.olive.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cooperative.olive.entity.VergerIssue;
import com.cooperative.olive.service.VergerIssueService;
import com.cooperative.olive.util.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController/** Dit à Spring que c'est une API REST */
@RequestMapping("/api/verger-issues")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class VergerIssueController {

    private final VergerIssueService vergerIssueService;

    /** Returns all issues for the current user (replaces /api/signalements/mine). */
    @GetMapping("/mine")
    public ApiResponse<List<VergerIssue>> getMine() {
        return ApiResponse.success("Signalements récupérés avec succès.", vergerIssueService.getMine());
    }

    /** Returns all issues for a given verger (replaces /api/signalements/verger/{vergerId}). */
    @GetMapping("/verger/{vergerId}")
    public ApiResponse<List<VergerIssue>> getByVerger(@PathVariable String vergerId) {
        return ApiResponse.success("Signalements récupérés avec succès.", vergerIssueService.getByVerger(vergerId));
    }

    /** Returns all issues with optional filters (managers). */
    @GetMapping /**Indique une requête HTTP GET. */
    public ApiResponse<List<VergerIssue>> getAll(
        /**para optionnel Filtres */
            @RequestParam(required = false) String vergerId,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String gravite,
            @RequestParam(required = false) String description) {
        return ApiResponse.success("Signalements récupérés.", vergerIssueService.getAll(vergerId, statut, type, gravite, description));
    }

    @GetMapping("/{id}")
    public ApiResponse<VergerIssue> getById(@PathVariable String id) {
        return ApiResponse.success("Signalement récupéré.", vergerIssueService.getById(id));
    }

    @PostMapping
    public ApiResponse<VergerIssue> create(@Valid @RequestBody VergerIssue issue) {
        return ApiResponse.success("Signalement créé avec succès.", vergerIssueService.create(issue));
    }

    @PutMapping("/{id}")
    public ApiResponse<VergerIssue> update(@PathVariable String id, @Valid @RequestBody VergerIssue issue) {
        return ApiResponse.success("Signalement mis à jour avec succès.", vergerIssueService.update(id, issue));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        vergerIssueService.delete(id);
        return ApiResponse.success("Signalement supprimé avec succès.");
    }
}
