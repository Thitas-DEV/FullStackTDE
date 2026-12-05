package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.ApiMessageResponse;
import com.unifan.FullStackTDE.dto.QuestionDTO;
import com.unifan.FullStackTDE.dto.QuestionReviewDTO;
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

@RestController
@RequestMapping("/questions")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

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
