package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.ExamDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/exams")
public class ExamController {

    @Autowired
    private ExamService examService;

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
    @PreAuthorize("hasAnyRole('AUTOR', 'ADMIN')")
    public ResponseEntity<ExamDTO> create(
            @RequestBody @Valid ExamDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.create(data, loggedInUser));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('AUTOR', 'ADMIN')")
    public ResponseEntity<ExamDTO> update(
            @PathVariable Integer id,
            @RequestBody @Valid ExamDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(examService.update(id, data, loggedInUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('AUTOR', 'ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Integer id,
            @AuthenticationPrincipal User loggedInUser) {
        examService.delete(id, loggedInUser);
        return ResponseEntity.noContent().build();
    }
}
