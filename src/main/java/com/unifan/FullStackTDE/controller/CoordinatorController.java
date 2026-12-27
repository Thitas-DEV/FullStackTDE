package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.ApiMessageResponse;
import com.unifan.FullStackTDE.dto.CoordinatorExamDecisionDTO;
import com.unifan.FullStackTDE.dto.CoordinatorExamReviewDTO;
import com.unifan.FullStackTDE.dto.CoordinatorProfessorDTO;
import com.unifan.FullStackTDE.dto.CourseDTO;
import com.unifan.FullStackTDE.dto.CourseExamTemplateSelectionDTO;
import com.unifan.FullStackTDE.dto.CreateInviteDTO;
import com.unifan.FullStackTDE.dto.ExamDeadlineDTO;
import com.unifan.FullStackTDE.dto.ExamDeadlineRequestDTO;
import com.unifan.FullStackTDE.dto.ExamTemplateDTO;
import com.unifan.FullStackTDE.dto.InviteResponseDTO;
import com.unifan.FullStackTDE.dto.SubjectDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.CoordinatorService;
import com.unifan.FullStackTDE.service.FacultyInviteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/coordinator")
@PreAuthorize("hasRole('COORDENADOR')")
public class CoordinatorController {

    private final CoordinatorService coordinatorService;
    private final FacultyInviteService facultyInviteService;

    public CoordinatorController(
            CoordinatorService coordinatorService,
            FacultyInviteService facultyInviteService) {
        this.coordinatorService = coordinatorService;
        this.facultyInviteService = facultyInviteService;
    }

    @GetMapping("/courses")
    public ResponseEntity<List<CourseDTO>> listAllocatedCourses(@AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(coordinatorService.listAllocatedCourses(coordinator));
    }

    @GetMapping("/professors")
    public ResponseEntity<List<CoordinatorProfessorDTO>> listAvailableProfessors() {
        return ResponseEntity.ok(coordinatorService.listAvailableProfessors());
    }

    @GetMapping("/courses/{courseId}/subjects")
    public ResponseEntity<List<SubjectDTO>> listCourseSubjects(
            @PathVariable Integer courseId,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(coordinatorService.listCourseSubjects(courseId, coordinator));
    }

    @PostMapping("/courses/{courseId}/subjects")
    public ResponseEntity<SubjectDTO> addSubjectToCourse(
            @PathVariable Integer courseId,
            @RequestBody @Valid SubjectDTO data,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(coordinatorService.addSubjectToCourse(courseId, data, coordinator));
    }

    @DeleteMapping("/courses/{courseId}/subjects/{subjectId}")
    public ResponseEntity<ApiMessageResponse> removeSubjectFromCourse(
            @PathVariable Integer courseId,
            @PathVariable Integer subjectId,
            @AuthenticationPrincipal User coordinator) {
        coordinatorService.removeSubjectFromCourse(courseId, subjectId, coordinator);
        return ResponseEntity.ok(ApiMessageResponse.of("Disciplina desvinculada do curso com sucesso", subjectId));
    }

    @GetMapping("/courses/{courseId}/professors")
    public ResponseEntity<List<CoordinatorProfessorDTO>> listAllocatedProfessors(
            @PathVariable Integer courseId,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(coordinatorService.listAllocatedProfessors(courseId, coordinator));
    }

    @PostMapping("/courses/{courseId}/professors/{professorId}/subjects/{subjectId}")
    public ResponseEntity<CoordinatorProfessorDTO> allocateProfessorToSubject(
            @PathVariable Integer courseId,
            @PathVariable Integer professorId,
            @PathVariable Integer subjectId,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(
                coordinatorService.allocateProfessorToSubject(courseId, professorId, subjectId, coordinator));
    }

    @DeleteMapping("/courses/{courseId}/professors/{professorId}/subjects/{subjectId}")
    public ResponseEntity<ApiMessageResponse> unallocateProfessorFromSubject(
            @PathVariable Integer courseId,
            @PathVariable Integer professorId,
            @PathVariable Integer subjectId,
            @AuthenticationPrincipal User coordinator) {
        coordinatorService.unallocateProfessorFromSubject(courseId, professorId, subjectId, coordinator);
        return ResponseEntity.ok(ApiMessageResponse.of("Professor desvinculado da disciplina com sucesso", professorId));
    }

    @DeleteMapping("/courses/{courseId}/professors/{professorId}")
    public ResponseEntity<ApiMessageResponse> removeProfessorFromCourse(
            @PathVariable Integer courseId,
            @PathVariable Integer professorId,
            @AuthenticationPrincipal User coordinator) {
        coordinatorService.removeProfessorFromCourse(courseId, professorId, coordinator);
        return ResponseEntity.ok(ApiMessageResponse.of("Professor removido do curso com sucesso", professorId));
    }

    @GetMapping("/courses/{courseId}/invites")
    public ResponseEntity<List<InviteResponseDTO>> listActiveInvites(
            @PathVariable Integer courseId,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(facultyInviteService.listActiveInvites(courseId, coordinator));
    }

    @PostMapping("/courses/{courseId}/invites")
    public ResponseEntity<InviteResponseDTO> createInvite(
            @PathVariable Integer courseId,
            @RequestBody(required = false) @Valid CreateInviteDTO data,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(facultyInviteService.createInvite(courseId, data, coordinator));
    }

    @DeleteMapping("/courses/{courseId}/invites/{inviteId}")
    public ResponseEntity<ApiMessageResponse> revokeInvite(
            @PathVariable Integer courseId,
            @PathVariable Long inviteId,
            @AuthenticationPrincipal User coordinator) {
        facultyInviteService.revokeInvite(courseId, inviteId, coordinator);
        return ResponseEntity.ok(ApiMessageResponse.of("Convite revogado com sucesso", inviteId));
    }

    @GetMapping("/courses/{courseId}/exams")
    public ResponseEntity<List<CoordinatorExamReviewDTO>> listCourseSubmittedExams(
            @PathVariable Integer courseId,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(coordinatorService.listCourseSubmittedExams(courseId, coordinator));
    }

    @PatchMapping("/exams/{examId}/review")
    public ResponseEntity<CoordinatorExamReviewDTO> reviewSubmittedExam(
            @PathVariable Integer examId,
            @RequestBody @Valid CoordinatorExamDecisionDTO decision,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(coordinatorService.reviewSubmittedExam(examId, decision, coordinator));
    }

    @GetMapping("/courses/{courseId}/deadlines")
    public ResponseEntity<List<ExamDeadlineDTO>> listCourseDeadlines(
            @PathVariable Integer courseId,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(coordinatorService.listCourseDeadlines(courseId, coordinator));
    }

    @PostMapping("/courses/{courseId}/deadlines")
    public ResponseEntity<ExamDeadlineDTO> createCourseDeadline(
            @PathVariable Integer courseId,
            @RequestBody @Valid ExamDeadlineRequestDTO payload,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(coordinatorService.createCourseDeadline(courseId, payload, coordinator));
    }

    @PutMapping("/deadlines/{deadlineId}")
    public ResponseEntity<ExamDeadlineDTO> updateDeadline(
            @PathVariable Integer deadlineId,
            @RequestBody @Valid ExamDeadlineRequestDTO payload,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(coordinatorService.updateDeadline(deadlineId, payload, coordinator));
    }

    @DeleteMapping("/deadlines/{deadlineId}")
    public ResponseEntity<ApiMessageResponse> deleteDeadline(
            @PathVariable Integer deadlineId,
            @AuthenticationPrincipal User coordinator) {
        coordinatorService.deleteDeadline(deadlineId, coordinator);
        return ResponseEntity.ok(ApiMessageResponse.of("Prazo de entrega removido com sucesso", deadlineId));
    }

    @GetMapping("/exam-templates")
    public ResponseEntity<List<ExamTemplateDTO>> listAvailableExamTemplates() {
        return ResponseEntity.ok(coordinatorService.listAvailableExamTemplates());
    }

    @PutMapping("/courses/{courseId}/exam-template")
    public ResponseEntity<CourseDTO> updateCourseExamTemplate(
            @PathVariable Integer courseId,
            @RequestBody CourseExamTemplateSelectionDTO payload,
            @AuthenticationPrincipal User coordinator) {
        return ResponseEntity.ok(
                coordinatorService.updateCourseExamTemplate(
                        courseId,
                        payload != null ? payload.getExamTemplateId() : null,
                        coordinator));
    }
}
