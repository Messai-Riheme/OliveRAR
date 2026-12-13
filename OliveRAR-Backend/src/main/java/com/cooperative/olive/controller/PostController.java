package com.cooperative.olive.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.cooperative.olive.entity.Commentaire;
import com.cooperative.olive.entity.Post;
import com.cooperative.olive.service.PostService;


@RestController
@RequestMapping("/api/posts")
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('AGRICULTEUR')")
public class PostController {

    @Autowired
    private PostService postService;

    // CREATE
    @PostMapping
    public ResponseEntity<Post> creerPost(
            @RequestPart("post") Post post,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.ok(postService.creerPost(post, file));
    }

    // GET ALL
    @GetMapping
    public ResponseEntity<Page<Post>> getPosts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(postService.getTousLesPosts(pageable));
    }

    // GET ONE
    @GetMapping("/{id}")
    public ResponseEntity<Post> getPost(@PathVariable String id) {
        return ResponseEntity.ok(postService.getPostById(id));
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id, @RequestHeader("X-User-Id") String userId) {
        postService.supprimerPostSecurise(id, userId);
        return ResponseEntity.noContent().build();
    }

    // LIKE
    @PutMapping("/{id}/like")
    public ResponseEntity<Post> like(@PathVariable String id, @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(postService.likePost(id, userId));
    }

    // COMMENTER
    @PostMapping("/{id}/commentaires")
    public ResponseEntity<Post> commenter(
            @PathVariable String id,
            @RequestBody Commentaire commentaire) {

        return ResponseEntity.ok(
                postService.ajouterCommentaire(id, commentaire)
        );
    }

    // DELETE COMMENTAIRE
    @DeleteMapping("/{postId}/commentaires/{commentaireId}")
    public ResponseEntity<Void> supprimerCommentaire(
            @PathVariable String postId,
            @PathVariable String commentaireId,
            @RequestHeader("X-User-Id") String userId) {
        
        postService.supprimerCommentaire(postId, commentaireId, userId);
        return ResponseEntity.noContent().build();
    }
}