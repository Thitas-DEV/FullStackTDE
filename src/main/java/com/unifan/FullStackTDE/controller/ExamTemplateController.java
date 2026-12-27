package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.ApiMessageResponse;
import com.unifan.FullStackTDE.dto.ExamTemplateCompileRequestDTO;
import com.unifan.FullStackTDE.dto.ExamTemplateDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.service.ExamTemplateService;
import com.unifan.FullStackTDE.service.LatexPdfCompilerService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/exam-templates")
public class ExamTemplateController {

    private final ExamTemplateService examTemplateService;

    public ExamTemplateController(ExamTemplateService examTemplateService) {
        this.examTemplateService = examTemplateService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COORDENADOR', 'PROFESSOR')")
    public ResponseEntity<List<ExamTemplateDTO>> listAll(
            @RequestParam(required = false) Boolean activeOnly,
            @AuthenticationPrincipal User loggedInUser) {
        boolean isAdmin = loggedInUser != null
                && loggedInUser.getRole() == UserRole.ADMIN;
        boolean filterActive = !isAdmin || Boolean.TRUE.equals(activeOnly);
        return ResponseEntity.ok(examTemplateService.listAll(filterActive));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COORDENADOR', 'PROFESSOR')")
    public ResponseEntity<ExamTemplateDTO> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(examTemplateService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExamTemplateDTO> create(
            @RequestBody @Valid ExamTemplateDTO payload,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(examTemplateService.create(payload, loggedInUser));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExamTemplateDTO> update(
            @PathVariable Integer id,
            @RequestBody @Valid ExamTemplateDTO payload) {
        return ResponseEntity.ok(examTemplateService.update(id, payload));
    }

    @PatchMapping("/{id}/default")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExamTemplateDTO> setDefault(@PathVariable Integer id) {
        return ResponseEntity.ok(examTemplateService.setUniversityDefault(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiMessageResponse> delete(@PathVariable Integer id) {
        examTemplateService.delete(id);
        return ResponseEntity.ok(ApiMessageResponse.of("Modelo de prova removido com sucesso", id));
    }

    @PostMapping("/compile-preview")
    @PreAuthorize("hasAnyRole('ADMIN', 'COORDENADOR')")
    public ResponseEntity<byte[]> compilePreview(@RequestBody @Valid ExamTemplateCompileRequestDTO payload) {
        LatexPdfCompilerService.CompiledPdfResult result = examTemplateService.compileDraft(payload);
        String safeCode = payload.getCode() != null && !payload.getCode().isBlank()
                ? payload.getCode().replaceAll("[^A-Za-z0-9_-]", "-")
                : "preview-modelo";
        return buildPdfResponse(result, safeCode + ".pdf");
    }

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'COORDENADOR', 'PROFESSOR')")
    public ResponseEntity<byte[]> getTemplatePdf(
            @PathVariable Integer id,
            @RequestParam(required = false) String courseName) {
        ExamTemplateDTO dto = examTemplateService.findById(id);
        LatexPdfCompilerService.CompiledPdfResult result = examTemplateService.compileSavedTemplate(id, courseName);
        return buildPdfResponse(result, dto.getCode().toLowerCase() + "-modelo.pdf");
    }

    @GetMapping(value = "/{id}/tex", produces = "application/x-tex;charset=UTF-8")
    @PreAuthorize("hasAnyRole('ADMIN', 'COORDENADOR', 'PROFESSOR')")
    public ResponseEntity<byte[]> downloadLatexSource(@PathVariable Integer id) {
        ExamTemplateDTO dto = examTemplateService.findById(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/x-tex;charset=UTF-8"));
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(dto.getCode().toLowerCase() + ".tex").build());
        return ResponseEntity.ok()
                .headers(headers)
                .body(dto.getLatexSource().getBytes(StandardCharsets.UTF_8));
    }

    private ResponseEntity<byte[]> buildPdfResponse(
            LatexPdfCompilerService.CompiledPdfResult result,
            String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline().filename(filename).build());
        headers.add("X-Latex-Compiler", result.compilerUsed());
        return ResponseEntity.ok()
                .headers(headers)
                .body(result.pdfBytes());
    }
}
