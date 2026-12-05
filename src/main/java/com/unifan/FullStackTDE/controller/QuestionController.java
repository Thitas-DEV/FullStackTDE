package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.ApiMessageResponse;
import com.unifan.FullStackTDE.dto.QuestionDTO;
import com.unifan.FullStackTDE.dto.QuestionDraftSummaryDTO;
import com.unifan.FullStackTDE.dto.QuestionReviewDTO;
import com.unifan.FullStackTDE.dto.QuestionStudioDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.QuestionDifficulty;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/questions")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    // -------------------------------------------------------------------------
    // Estúdio de Questões — Rascunho & Envio (PROFESSOR e COORDENADOR)
    // -------------------------------------------------------------------------

    @GetMapping("/my-drafts")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<List<QuestionDraftSummaryDTO>> listMyDrafts(
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.listMyDrafts(loggedInUser));
    }

    @GetMapping("/studio/{id}")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<QuestionStudioDTO> getStudioQuestion(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.getStudioQuestion(id, loggedInUser));
    }

    @PostMapping("/draft")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<QuestionStudioDTO> createDraft(
            @RequestBody QuestionStudioDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(questionService.saveDraft(null, data, loggedInUser));
    }

    @PutMapping("/{id}/draft")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<QuestionStudioDTO> updateDraft(
            @PathVariable Integer id,
            @RequestBody QuestionStudioDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.saveDraft(id, data, loggedInUser));
    }

    @PostMapping("/submit")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<QuestionStudioDTO> createAndSubmit(
            @RequestBody QuestionStudioDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(questionService.submitFromStudio(null, data, loggedInUser));
    }

    @PutMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<QuestionStudioDTO> updateAndSubmit(
            @PathVariable Integer id,
            @RequestBody QuestionStudioDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.submitFromStudio(id, data, loggedInUser));
    }

    @DeleteMapping("/{id}/draft")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<ApiMessageResponse> deleteDraft(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        questionService.deleteDraft(id, loggedInUser);
        return ResponseEntity.ok(ApiMessageResponse.of("Rascunho removido com sucesso", id));
    }

    // -------------------------------------------------------------------------
    // Listagem, Revisão & CRUD legado
    // -------------------------------------------------------------------------

    @GetMapping
    public ResponseEntity<Page<QuestionDTO>> listAll(
            @RequestParam(required = false) Integer subjectId,
            @RequestParam(required = false) QuestionStatus status,
            @RequestParam(required = false) QuestionDifficulty difficulty,
            Pageable pageable) {
        return ResponseEntity.ok(questionService.findAll(subjectId, status, difficulty, pageable));
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<Page<QuestionDTO>> listAllBySubject(
            @PathVariable Integer subjectId,
            Pageable pageable,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.findAllBySubjectId(subjectId, pageable, loggedInUser));
    }

    @GetMapping("/{id}")
    public ResponseEntity<QuestionDTO> getById(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.findById(id, loggedInUser));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR', 'ADMIN')")
    public ResponseEntity<QuestionDTO> create(
            @RequestBody @Valid QuestionDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(questionService.create(data, loggedInUser));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR', 'ADMIN')")
    public ResponseEntity<QuestionDTO> update(
            @PathVariable Integer id,
            @RequestBody @Valid QuestionDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.update(id, data, loggedInUser));
    }

    @PatchMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR', 'ADMIN')")
    public ResponseEntity<QuestionDTO> review(
            @PathVariable Integer id,
            @RequestBody @Valid QuestionReviewDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(questionService.review(id, data, loggedInUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR', 'ADMIN')")
    public ResponseEntity<ApiMessageResponse> delete(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        questionService.delete(id, loggedInUser);
        return ResponseEntity.ok(ApiMessageResponse.of("Questão removida com sucesso", id));
    }
}
