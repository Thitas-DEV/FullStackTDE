package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.QuestionTemplateDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.QuestionTemplateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/question-templates")
@PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
public class QuestionTemplateController {

    private final QuestionTemplateService service;

    public QuestionTemplateController(QuestionTemplateService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<QuestionTemplateDTO>> listMine(@AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(service.listMine(loggedInUser));
    }

    @PostMapping
    public ResponseEntity<QuestionTemplateDTO> create(
            @RequestBody @Valid QuestionTemplateDTO payload,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(service.create(payload, loggedInUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        service.delete(id, loggedInUser);
        return ResponseEntity.noContent().build();
    }
}
