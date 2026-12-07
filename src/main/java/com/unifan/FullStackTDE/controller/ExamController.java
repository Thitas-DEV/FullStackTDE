package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.ApiMessageResponse;
import com.unifan.FullStackTDE.dto.ExamAssemblyDTO;
import com.unifan.FullStackTDE.dto.ExamCatalogItemDTO;
import com.unifan.FullStackTDE.dto.ExamDTO;
import com.unifan.FullStackTDE.dto.ExamDeadlineDTO;
import com.unifan.FullStackTDE.dto.ExamSummaryDTO;
import com.unifan.FullStackTDE.dto.ExamVaultQuestionDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.ExamService;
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
@RequestMapping("/exams")
@PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
public class ExamController {

    @Autowired
    private ExamService examService;

    // -------------------------------------------------------------------------
    // Montagem de Provas (Exam Assembly Workspace)
    // -------------------------------------------------------------------------

    @GetMapping("/catalog")
    public ResponseEntity<List<ExamCatalogItemDTO>> getCatalog() {
        return ResponseEntity.ok(examService.getCatalog());
    }

    @GetMapping("/deadlines")
    public ResponseEntity<List<ExamDeadlineDTO>> getActiveDeadlines(
            @RequestParam(required = false) Integer courseId) {
        return ResponseEntity.ok(examService.getActiveDeadlines(courseId));
    }

    @GetMapping("/vault")
    public ResponseEntity<List<ExamVaultQuestionDTO>> getVaultQuestions(
            @RequestParam(required = false) Integer subjectId) {
        return ResponseEntity.ok(examService.getVaultQuestions(subjectId));
    }

    @GetMapping("/my-exams")
    public ResponseEntity<List<ExamSummaryDTO>> listMyExams(
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.listMyExams(loggedInUser));
    }

    @GetMapping("/assembly/{id}")
    public ResponseEntity<ExamAssemblyDTO> getAssemblyById(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.getAssemblyById(id, loggedInUser));
    }

    @PostMapping("/assembly")
    public ResponseEntity<ExamAssemblyDTO> createAssembly(
            @RequestBody ExamAssemblyDTO payload,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(examService.saveOrSubmitAssembly(null, payload, loggedInUser));
    }

    @PutMapping("/assembly/{id}")
    public ResponseEntity<ExamAssemblyDTO> updateAssembly(
            @PathVariable Integer id,
            @RequestBody ExamAssemblyDTO payload,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.saveOrSubmitAssembly(id, payload, loggedInUser));
    }

    // -------------------------------------------------------------------------
    // Rotas legadas
    // -------------------------------------------------------------------------

    @GetMapping
    public ResponseEntity<Page<ExamDTO>> listAll(
            Pageable pageable,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.findAll(pageable, loggedInUser));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExamDTO> getById(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.findById(id, loggedInUser));
    }

    @PostMapping
    public ResponseEntity<ExamDTO> create(
            @RequestBody @Valid ExamDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(examService.create(data, loggedInUser));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExamDTO> update(
            @PathVariable Integer id,
            @RequestBody @Valid ExamDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.update(id, data, loggedInUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiMessageResponse> delete(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        examService.delete(id, loggedInUser);
        return ResponseEntity.ok(ApiMessageResponse.of("Avaliação removida com sucesso", id));
    }
}
