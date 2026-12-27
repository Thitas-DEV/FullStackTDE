package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.CoordinatorExamDecisionDTO;
import com.unifan.FullStackTDE.dto.CoordinatorExamReviewDTO;
import com.unifan.FullStackTDE.dto.CoordinatorProfessorDTO;
import com.unifan.FullStackTDE.dto.CourseDTO;
import com.unifan.FullStackTDE.dto.ExamDeadlineDTO;
import com.unifan.FullStackTDE.dto.ExamDeadlineRequestDTO;
import com.unifan.FullStackTDE.dto.ExamTemplateDTO;
import com.unifan.FullStackTDE.dto.SubjectDTO;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.model.CourseSubject;
import com.unifan.FullStackTDE.model.Exam;
import com.unifan.FullStackTDE.model.ExamDeadline;
import com.unifan.FullStackTDE.model.ExamQuestion;
import com.unifan.FullStackTDE.model.ExamTemplate;
import com.unifan.FullStackTDE.model.Question;
import com.unifan.FullStackTDE.model.Subject;
import com.unifan.FullStackTDE.model.Subtopic;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.ExamStatus;
import com.unifan.FullStackTDE.model.enums.NotificationType;
import com.unifan.FullStackTDE.model.enums.QuestionType;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.CourseRepository;
import com.unifan.FullStackTDE.repository.CourseSubjectRepository;
import com.unifan.FullStackTDE.repository.ExamDeadlineRepository;
import com.unifan.FullStackTDE.repository.ExamQuestionRepository;
import com.unifan.FullStackTDE.repository.ExamRepository;
import com.unifan.FullStackTDE.repository.ExamTemplateRepository;
import com.unifan.FullStackTDE.repository.QuestionAlternativeRepository;
import com.unifan.FullStackTDE.repository.QuestionAttachmentRepository;
import com.unifan.FullStackTDE.repository.SubjectRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CoordinatorService {

    private static final List<ExamStatus> REVIEWABLE_EXAM_STATUSES = List.of(
            ExamStatus.SUBMITTED,
            ExamStatus.APPROVED,
            ExamStatus.REJECTED
    );

    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final CourseSubjectRepository courseSubjectRepository;
    private final UserRepository userRepository;
    private final ExamRepository examRepository;
    private final ExamDeadlineRepository examDeadlineRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final QuestionAlternativeRepository alternativeRepository;
    private final QuestionAttachmentRepository attachmentRepository;
    private final NotificationService notificationService;
    private final ExamTemplateRepository examTemplateRepository;
    private final ExamTemplateService examTemplateService;

    public CoordinatorService(
            CourseRepository courseRepository,
            SubjectRepository subjectRepository,
            CourseSubjectRepository courseSubjectRepository,
            UserRepository userRepository,
            ExamRepository examRepository,
            ExamDeadlineRepository examDeadlineRepository,
            ExamQuestionRepository examQuestionRepository,
            QuestionAlternativeRepository alternativeRepository,
            QuestionAttachmentRepository attachmentRepository,
            NotificationService notificationService,
            ExamTemplateRepository examTemplateRepository,
            ExamTemplateService examTemplateService) {
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.courseSubjectRepository = courseSubjectRepository;
        this.userRepository = userRepository;
        this.examRepository = examRepository;
        this.examDeadlineRepository = examDeadlineRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.alternativeRepository = alternativeRepository;
        this.attachmentRepository = attachmentRepository;
        this.notificationService = notificationService;
        this.examTemplateRepository = examTemplateRepository;
        this.examTemplateService = examTemplateService;
    }

    @Transactional(readOnly = true)
    public List<CourseDTO> listAllocatedCourses(User coordinator) {
        return courseRepository.findAllByUserId(coordinator.getId())
                .stream()
                .map(this::toCourseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CoordinatorProfessorDTO> listAvailableProfessors() {
        return userRepository.findAllByRoleOrderByNameAsc(UserRole.PROFESSOR)
                .stream()
                .map(prof -> CoordinatorProfessorDTO.builder()
                        .id(prof.getId())
                        .name(prof.getName())
                        .email(prof.getEmail())
                        .subjectIds(List.of())
                        .subjectNames(List.of())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectDTO> listCourseSubjects(Integer courseId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        return courseSubjectRepository.findAllByCourseIdOrderBySubjectNameAsc(courseId)
                .stream()
                .map(cs -> toSubjectDTO(cs.getSubject()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CoordinatorProfessorDTO> listAllocatedProfessors(Integer courseId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        Set<Integer> courseSubjectIds = getCourseSubjectIds(courseId);
        return userRepository.findAllByCourseIdAndRoleWithSubjects(courseId, UserRole.PROFESSOR)
                .stream()
                .map(prof -> toProfessorDTO(prof, courseSubjectIds))
                .toList();
    }

    @Transactional
    public SubjectDTO addSubjectToCourse(Integer courseId, SubjectDTO dto, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso não encontrado"));

        String normalizedName = dto.getName().trim();
        Subject subject = subjectRepository.findByNameIgnoreCase(normalizedName)
                .orElseGet(() -> subjectRepository.save(
                        Subject.builder()
                                .name(normalizedName)
                                .workload(dto.getWorkload())
                                .description(dto.getDescription())
                                .shift(dto.getShift())
                                .build()
                ));

        if (!courseSubjectRepository.existsByCourseIdAndSubjectId(courseId, subject.getId())) {
            courseSubjectRepository.save(
                    CourseSubject.builder()
                            .course(course)
                            .subject(subject)
                            .build()
            );
        }

        return toSubjectDTO(subject);
    }

    @Transactional
    public void removeSubjectFromCourse(Integer courseId, Integer subjectId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        CourseSubject link = courseSubjectRepository.findByCourseIdAndSubjectId(courseId, subjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Disciplina não vinculada a este curso"));

        courseSubjectRepository.delete(link);

        List<User> courseProfessors = userRepository.findAllByCourseIdAndRoleWithSubjects(courseId, UserRole.PROFESSOR);
        for (User prof : courseProfessors) {
            if (prof.getSubjects() != null && prof.getSubjects().removeIf(s -> s.getId().equals(subjectId))) {
                userRepository.save(prof);
            }
        }
    }

    @Transactional
    public CoordinatorProfessorDTO allocateProfessorToSubject(
            Integer courseId,
            Integer professorId,
            Integer subjectId,
            User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso não encontrado"));

        if (!courseSubjectRepository.existsByCourseIdAndSubjectId(courseId, subjectId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Disciplina não pertence a este curso");
        }

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disciplina não encontrada"));

        User professor = userRepository.findById(professorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professor não encontrado"));

        if (professor.getRole() != UserRole.PROFESSOR) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O usuário informado não possui cargo PROFESSOR");
        }

        if (professor.getCourses() == null) {
            professor.setCourses(new ArrayList<>());
        }
        boolean alreadyInCourse = professor.getCourses().stream()
                .anyMatch(c -> c.getId().equals(courseId));
        if (!alreadyInCourse) {
            professor.getCourses().add(course);
        }

        if (professor.getSubjects() == null) {
            professor.setSubjects(new ArrayList<>());
        }
        boolean alreadyInSubject = professor.getSubjects().stream()
                .anyMatch(s -> s.getId().equals(subjectId));
        if (!alreadyInSubject) {
            professor.getSubjects().add(subject);
        }

        User saved = userRepository.save(professor);
        return toProfessorDTO(saved, getCourseSubjectIds(courseId));
    }

    @Transactional
    public void unallocateProfessorFromSubject(
            Integer courseId,
            Integer professorId,
            Integer subjectId,
            User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        User professor = userRepository.findById(professorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professor não encontrado"));

        if (professor.getSubjects() != null && professor.getSubjects().removeIf(s -> s.getId().equals(subjectId))) {
            userRepository.save(professor);
        }
    }

    @Transactional
    public void removeProfessorFromCourse(Integer courseId, Integer professorId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        User professor = userRepository.findById(professorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professor não encontrado"));

        Set<Integer> courseSubjectIds = getCourseSubjectIds(courseId);
        if (professor.getCourses() != null) {
            professor.getCourses().removeIf(c -> c.getId().equals(courseId));
        }
        if (professor.getSubjects() != null && !courseSubjectIds.isEmpty()) {
            professor.getSubjects().removeIf(s -> courseSubjectIds.contains(s.getId()));
        }
        userRepository.save(professor);
    }

    private void assertCoordinatorAccess(Integer courseId, User coordinator) {
        if (!userRepository.existsByIdAndCoursesId(coordinator.getId(), courseId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não está alocado neste curso");
        }
    }

    private Set<Integer> getCourseSubjectIds(Integer courseId) {
        return courseSubjectRepository.findAllByCourseIdOrderBySubjectNameAsc(courseId)
                .stream()
                .map(cs -> cs.getSubject().getId())
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public List<ExamTemplateDTO> listAvailableExamTemplates() {
        return examTemplateService.listAll(true);
    }

    @Transactional
    public CourseDTO updateCourseExamTemplate(Integer courseId, Integer examTemplateId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso não encontrado."));

        if (examTemplateId == null) {
            course.setExamTemplate(null);
        } else {
            ExamTemplate template = examTemplateRepository.findById(examTemplateId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modelo de prova não encontrado."));
            if (!template.isActive()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este modelo de prova não está ativo na universidade.");
            }
            course.setExamTemplate(template);
        }

        return toCourseDTO(courseRepository.save(course));
    }

    private CourseDTO toCourseDTO(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setName(course.getName());
        dto.setDescription(course.getDescription());
        dto.setClassFormat(course.getClassFormat());
        if (course.getExamTemplate() != null) {
            dto.setExamTemplateId(course.getExamTemplate().getId());
            dto.setExamTemplateName(course.getExamTemplate().getName());
            dto.setExamTemplateCode(course.getExamTemplate().getCode());
        }
        return dto;
    }

    private SubjectDTO toSubjectDTO(Subject subject) {
        SubjectDTO dto = new SubjectDTO();
        dto.setId(subject.getId());
        dto.setName(subject.getName());
        dto.setWorkload(subject.getWorkload());
        dto.setDescription(subject.getDescription());
        dto.setShift(subject.getShift());
        return dto;
    }

    private CoordinatorProfessorDTO toProfessorDTO(User professor, Set<Integer> courseSubjectIds) {
        List<Subject> courseSubjects = professor.getSubjects() == null
                ? List.of()
                : professor.getSubjects().stream()
                .filter(s -> courseSubjectIds.contains(s.getId()))
                .toList();

        return CoordinatorProfessorDTO.builder()
                .id(professor.getId())
                .name(professor.getName())
                .email(professor.getEmail())
                .subjectIds(courseSubjects.stream().map(Subject::getId).toList())
                .subjectNames(courseSubjects.stream().map(Subject::getName).toList())
                .build();
    }

    // -------------------------------------------------------------------------
    // Revisão de Provas Enviadas pelos Professores
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CoordinatorExamReviewDTO> listCourseSubmittedExams(Integer courseId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        return examRepository
                .findAllByCourseIdAndStatusInOrderByUpdatedAtDesc(courseId, REVIEWABLE_EXAM_STATUSES)
                .stream()
                .map(this::toExamReviewDTO)
                .toList();
    }

    @Transactional
    public CoordinatorExamReviewDTO reviewSubmittedExam(
            Integer examId,
            CoordinatorExamDecisionDTO decision,
            User coordinator) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prova não encontrada."));

        if (exam.getCourse() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prova sem curso vinculado.");
        }
        assertCoordinatorAccess(exam.getCourse().getId(), coordinator);

        if (exam.getStatus() == ExamStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rascunhos ainda não enviados não podem ser avaliados.");
        }

        String normalized = decision.getStatus() != null ? decision.getStatus().trim().toUpperCase() : "";
        String feedback = decision.getFeedback() != null ? decision.getFeedback().trim() : "";

        ZonedDateTime now = ZonedDateTime.now();
        String subjectName = exam.getSubject() != null ? exam.getSubject().getName() : "Disciplina";
        String examTypeLabel = exam.getExamType() != null ? exam.getExamType().name() : "AV1";

        if ("APPROVED".equals(normalized)) {
            exam.setStatus(ExamStatus.APPROVED);
            exam.setApprovedAt(now);
            exam.setReviewedBy(coordinator);
            exam.setReviewedAt(now);
            String finalFeedback = feedback.isEmpty()
                    ? "Prova aprovada pela coordenação e liberada para impressão."
                    : feedback;
            exam.setReviewFeedback(finalFeedback);

            Exam saved = examRepository.save(exam);
            notificationService.notifyUser(
                    saved.getAuthor(),
                    coordinator,
                    NotificationType.EXAM_APPROVED,
                    "Prova #" + saved.getId() + " aprovada — " + subjectName + " (" + examTypeLabel + ")",
                    finalFeedback,
                    "/exam-assembly?examId=" + saved.getId(),
                    saved.getId()
            );
            return toExamReviewDTO(saved);
        } else if ("REJECTED".equals(normalized)) {
            if (feedback.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Informe um comentário com orientações de ajuste ao solicitar alterações.");
            }
            exam.setStatus(ExamStatus.REJECTED);
            exam.setApprovedAt(null);
            exam.setReviewedBy(coordinator);
            exam.setReviewedAt(now);
            exam.setReviewFeedback(feedback);

            Exam saved = examRepository.save(exam);
            notificationService.notifyUser(
                    saved.getAuthor(),
                    coordinator,
                    NotificationType.EXAM_RETURNED,
                    "Alterações solicitadas na Prova #" + saved.getId() + " — " + subjectName + " (" + examTypeLabel + ")",
                    feedback,
                    "/exam-assembly?examId=" + saved.getId(),
                    saved.getId()
            );
            return toExamReviewDTO(saved);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status inválido. Use APPROVED ou REJECTED.");
        }
    }

    private CoordinatorExamReviewDTO toExamReviewDTO(Exam exam) {
        List<ExamQuestion> eqs = examQuestionRepository.findAllByExamIdOrderByQuestionOrderAsc(exam.getId());
        List<CoordinatorExamReviewDTO.ReviewQuestionItem> questions = eqs.stream().map(eq -> {
            Question q = eq.getQuestion();
            String topic = (q.getSubtopics() != null && !q.getSubtopics().isEmpty())
                    ? q.getSubtopics().stream().map(Subtopic::getName).sorted().collect(Collectors.joining(", "))
                    : (q.getTitle() != null && !q.getTitle().isBlank() ? q.getTitle() : "Geral");

            List<CoordinatorExamReviewDTO.ReviewAlternativeItem> alts = alternativeRepository
                    .findAllByQuestionIdOrderByDisplayOrderAscIdAsc(q.getId())
                    .stream()
                    .map(a -> CoordinatorExamReviewDTO.ReviewAlternativeItem.builder()
                            .letter(a.getLabel() != null ? a.getLabel() : "")
                            .content(a.getContent() != null ? a.getContent() : "")
                            .isCorrect(Boolean.TRUE.equals(a.getCorrect()))
                            .build())
                    .toList();

            List<CoordinatorExamReviewDTO.ReviewAttachmentItem> atts = attachmentRepository
                    .findAllByQuestionIdOrderByDisplayOrderAscIdAsc(q.getId())
                    .stream()
                    .map(att -> CoordinatorExamReviewDTO.ReviewAttachmentItem.builder()
                            .clientId(att.getClientId())
                            .fileName(att.getFileName())
                            .caption(att.getCaption() != null ? att.getCaption() : "")
                            .url(att.getUrl())
                            .build())
                    .toList();

            return CoordinatorExamReviewDTO.ReviewQuestionItem.builder()
                    .id(q.getId())
                    .code("Q" + eq.getQuestionOrder() + " (#Q-" + String.format("%04d", q.getId()) + ")")
                    .title(q.getTitle() != null ? q.getTitle() : "")
                    .topic(topic)
                    .format(toFrontendFormat(q.getQuestionType()))
                    .points(eq.getScore() != null ? eq.getScore() : BigDecimal.ZERO)
                    .statement(q.getEnunciation() != null ? q.getEnunciation() : "")
                    .alternatives(alts)
                    .attachments(atts)
                    .build();
        }).toList();

        User author = exam.getAuthor();
        String profName = author != null ? author.getName() : "Docente";
        String profHandle = (author != null && author.getEmail() != null && author.getEmail().contains("@"))
                ? "@" + author.getEmail().substring(0, author.getEmail().indexOf('@'))
                : "@docente";

        String uiStatus = switch (exam.getStatus() != null ? exam.getStatus() : ExamStatus.SUBMITTED) {
            case APPROVED -> "approved";
            case REJECTED -> "rejected";
            default -> "pending";
        };

        BigDecimal maxScore = exam.getMaxScore() != null
                ? exam.getMaxScore()
                : BigDecimal.valueOf(exam.getValue() != null ? exam.getValue() : 100);

        return CoordinatorExamReviewDTO.builder()
                .id(exam.getId())
                .courseId(exam.getCourse() != null ? exam.getCourse().getId() : null)
                .courseName(exam.getCourse() != null ? exam.getCourse().getName() : "")
                .subjectId(exam.getSubject() != null ? exam.getSubject().getId() : null)
                .subjectName(exam.getSubject() != null ? exam.getSubject().getName() : "Disciplina")
                .subjectShift(exam.getSubject() != null && exam.getSubject().getShift() != null
                        ? exam.getSubject().getShift().name()
                        : "")
                .examType(exam.getExamType() != null ? exam.getExamType().name() : "AV1")
                .cohort(exam.getCohort() != null && !exam.getCohort().isBlank() ? exam.getCohort() : "Turma Padrão")
                .shift(exam.getShift() != null && !exam.getShift().isBlank() ? exam.getShift() : "Noturno")
                .status(uiStatus)
                .maxScore(maxScore)
                .professorName(profName)
                .professorHandle(profHandle)
                .reviewFeedback(exam.getReviewFeedback())
                .reviewedByName(exam.getReviewedBy() != null ? exam.getReviewedBy().getName() : null)
                .reviewedAt(exam.getReviewedAt())
                .revisionCount(exam.getRevisionCount() != null ? exam.getRevisionCount() : 0)
                .deadlineId(exam.getDeadline() != null ? exam.getDeadline().getId() : null)
                .deadlineTitle(exam.getDeadline() != null ? exam.getDeadline().getTitle() : null)
                .deadlineDueAt(exam.getDeadline() != null ? exam.getDeadline().getDueAt() : null)
                .submittedLate(exam.getDeadline() != null
                        && exam.getUpdatedAt() != null
                        && exam.getDeadline().getDueAt() != null
                        && exam.getUpdatedAt().isAfter(exam.getDeadline().getDueAt()))
                .updatedAt(exam.getUpdatedAt())
                .questions(questions)
                .build();
    }

    // -------------------------------------------------------------------------
    // Prazos de Entrega de Provas (Tasks do Coordenador)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ExamDeadlineDTO> listCourseDeadlines(Integer courseId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);
        return examDeadlineRepository.findAllByCourseIdOrderByDueAtAsc(courseId)
                .stream()
                .map(this::toDeadlineDTO)
                .toList();
    }

    @Transactional
    public ExamDeadlineDTO createCourseDeadline(Integer courseId, ExamDeadlineRequestDTO payload, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso não encontrado."));

        String title = payload.getTitle() != null ? payload.getTitle().trim() : "";
        if (title.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Título do prazo é obrigatório.");
        }
        if (payload.getDueAt() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data e hora limite são obrigatórias.");
        }

        String shiftScope = payload.getShiftScope() != null && !payload.getShiftScope().isBlank()
                ? payload.getShiftScope().trim()
                : "Todos os Turnos";

        ExamDeadline deadline = ExamDeadline.builder()
                .course(course)
                .createdBy(coordinator)
                .title(title)
                .description(payload.getDescription() != null && !payload.getDescription().isBlank()
                        ? payload.getDescription().trim()
                        : null)
                .shiftScope(shiftScope)
                .examType(payload.getExamType())
                .dueAt(payload.getDueAt())
                .active(payload.getActive() == null || Boolean.TRUE.equals(payload.getActive()))
                .build();

        ExamDeadline saved = examDeadlineRepository.save(deadline);
        String msg = saved.getDescription() != null && !saved.getDescription().isBlank()
                ? saved.getDescription()
                : "Novo prazo de entrega definido para o curso " + course.getName() + " (" + saved.getShiftScope() + ").";
        notificationService.notifyCourseProfessors(
                course,
                coordinator,
                NotificationType.DEADLINE_CREATED,
                "Novo prazo de entrega: " + saved.getTitle() + " (" + course.getName() + ")",
                msg,
                "/exam-assembly",
                saved.getId()
        );
        return toDeadlineDTO(saved);
    }

    @Transactional
    public ExamDeadlineDTO updateDeadline(Integer deadlineId, ExamDeadlineRequestDTO payload, User coordinator) {
        ExamDeadline deadline = examDeadlineRepository.findById(deadlineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prazo não encontrado."));
        assertCoordinatorAccess(deadline.getCourse().getId(), coordinator);

        if (payload.getTitle() != null && !payload.getTitle().isBlank()) {
            deadline.setTitle(payload.getTitle().trim());
        }
        deadline.setDescription(payload.getDescription() != null && !payload.getDescription().isBlank()
                ? payload.getDescription().trim()
                : null);
        if (payload.getShiftScope() != null && !payload.getShiftScope().isBlank()) {
            deadline.setShiftScope(payload.getShiftScope().trim());
        }
        deadline.setExamType(payload.getExamType());
        if (payload.getDueAt() != null) {
            deadline.setDueAt(payload.getDueAt());
        }
        if (payload.getActive() != null) {
            deadline.setActive(payload.getActive());
        }

        return toDeadlineDTO(examDeadlineRepository.save(deadline));
    }

    @Transactional
    public void deleteDeadline(Integer deadlineId, User coordinator) {
        ExamDeadline deadline = examDeadlineRepository.findById(deadlineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prazo não encontrado."));
        assertCoordinatorAccess(deadline.getCourse().getId(), coordinator);

        List<Exam> linkedExams = examRepository.findAllByDeadlineId(deadlineId);
        for (Exam exam : linkedExams) {
            exam.setDeadline(null);
        }
        if (!linkedExams.isEmpty()) {
            examRepository.saveAll(linkedExams);
        }

        examDeadlineRepository.delete(deadline);
    }

    private ExamDeadlineDTO toDeadlineDTO(ExamDeadline dl) {
        long submittedCount = examRepository.countByDeadlineIdAndStatusIn(dl.getId(), REVIEWABLE_EXAM_STATUSES);
        return ExamDeadlineDTO.builder()
                .id(dl.getId())
                .courseId(dl.getCourse().getId())
                .courseName(dl.getCourse().getName())
                .title(dl.getTitle())
                .description(dl.getDescription())
                .shiftScope(dl.getShiftScope())
                .examType(dl.getExamType())
                .dueAt(dl.getDueAt())
                .active(dl.getActive())
                .submittedCount(submittedCount)
                .createdByName(dl.getCreatedBy() != null ? dl.getCreatedBy().getName() : "Coordenação")
                .createdAt(dl.getCreatedAt())
                .build();
    }

    private String toFrontendFormat(QuestionType type) {
        if (type == null) return "Múltipla Escolha";
        return switch (type) {
            case MULTI_CHOICE -> "Múltipla Escolha";
            case MULTIPLE_ANSWER -> "Múltipla Seleção";
            case PARAGRAPH -> "Discursiva";
            case NUMERICAL -> "Numérica";
            default -> "Objetiva";
        };
    }
}
