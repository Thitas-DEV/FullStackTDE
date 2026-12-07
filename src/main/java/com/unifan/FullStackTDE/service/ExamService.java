package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.ExamAssemblyDTO;
import com.unifan.FullStackTDE.dto.ExamCatalogItemDTO;
import com.unifan.FullStackTDE.dto.ExamDTO;
import com.unifan.FullStackTDE.dto.ExamDeadlineDTO;
import com.unifan.FullStackTDE.dto.ExamSummaryDTO;
import com.unifan.FullStackTDE.dto.ExamVaultQuestionDTO;
import com.unifan.FullStackTDE.exception.BusinessException;
import com.unifan.FullStackTDE.exception.ForbiddenException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.*;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ExamService {

    private static final List<QuestionStatus> VAULT_STATUSES = List.of(
            QuestionStatus.APPROVED,
            QuestionStatus.REJECT,
            QuestionStatus.AWAIT_REVISION
    );

    @Autowired
    private ExamRepository examRepository;
    @Autowired
    private ExamDeadlineRepository examDeadlineRepository;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private SubjectRepository subjectRepository;
    @Autowired
    private CourseSubjectRepository courseSubjectRepository;
    @Autowired
    private QuestionRepository questionRepository;
    @Autowired
    private QuestionAlternativeRepository alternativeRepository;
    @Autowired
    private QuestionAttachmentRepository attachmentRepository;
    @Autowired
    private ExamQuestionRepository examQuestionRepository;
    @Autowired
    private GoalService goalService;
    @Autowired
    private NotificationService notificationService;

    // -------------------------------------------------------------------------
    // Montagem de Provas (Exam Assembly Workspace)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ExamCatalogItemDTO> getCatalog() {
        return courseSubjectRepository.findAllByOrderByCourseNameAscSubjectNameAsc().stream()
                .map(cs -> ExamCatalogItemDTO.builder()
                        .courseId(cs.getCourse().getId())
                        .courseName(cs.getCourse().getName())
                        .subjectId(cs.getSubject().getId())
                        .subjectName(cs.getSubject().getName())
                        .subjectShift(cs.getSubject().getShift() != null ? cs.getSubject().getShift().name() : null)
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamVaultQuestionDTO> getVaultQuestions(Integer subjectId) {
        List<Question> questions = subjectId != null
                ? questionRepository.findAllBySubjectIdAndQuestionStatusInOrderByUpdatedAtDesc(subjectId, VAULT_STATUSES)
                : questionRepository.findAllByQuestionStatusInOrderByUpdatedAtDesc(VAULT_STATUSES);

        return questions.stream().map(this::toVaultQuestionDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<ExamDeadlineDTO> getActiveDeadlines(Integer courseId) {
        List<ExamDeadline> list = courseId != null
                ? examDeadlineRepository.findAllByCourseIdAndActiveTrueOrderByDueAtAsc(courseId)
                : examDeadlineRepository.findAllByActiveTrueOrderByDueAtAsc();

        return list.stream()
                .map(dl -> ExamDeadlineDTO.builder()
                        .id(dl.getId())
                        .courseId(dl.getCourse().getId())
                        .courseName(dl.getCourse().getName())
                        .title(dl.getTitle())
                        .description(dl.getDescription())
                        .shiftScope(dl.getShiftScope())
                        .examType(dl.getExamType())
                        .dueAt(dl.getDueAt())
                        .active(dl.getActive())
                        .createdByName(dl.getCreatedBy() != null ? dl.getCreatedBy().getName() : "Coordenação")
                        .createdAt(dl.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamSummaryDTO> listMyExams(User loggedInUser) {
        return examRepository.findAllByAuthorIdOrderByUpdatedAtDesc(loggedInUser.getId()).stream()
                .map(exam -> {
                    int count = examQuestionRepository.findAllByExamId(exam.getId()).size();
                    BigDecimal maxScore = exam.getMaxScore() != null
                            ? exam.getMaxScore()
                            : BigDecimal.valueOf(exam.getValue() != null ? exam.getValue() : 100);
                    return ExamSummaryDTO.builder()
                            .id(exam.getId())
                            .cohort(exam.getCohort())
                            .courseName(exam.getCourse() != null ? exam.getCourse().getName() : null)
                            .subjectName(exam.getSubject() != null ? exam.getSubject().getName() : null)
                            .examType(exam.getExamType() != null ? exam.getExamType().name() : "AV1")
                            .status(exam.getStatus() != null ? exam.getStatus().name() : ExamStatus.DRAFT.name())
                            .maxScore(maxScore)
                            .questionCount(count)
                            .deadlineId(exam.getDeadline() != null ? exam.getDeadline().getId() : null)
                            .deadlineTitle(exam.getDeadline() != null ? exam.getDeadline().getTitle() : null)
                            .deadlineDueAt(exam.getDeadline() != null ? exam.getDeadline().getDueAt() : null)
                            .reviewFeedback(exam.getReviewFeedback())
                            .reviewedByName(exam.getReviewedBy() != null ? exam.getReviewedBy().getName() : null)
                            .reviewedAt(exam.getReviewedAt())
                            .revisionCount(exam.getRevisionCount() != null ? exam.getRevisionCount() : 0)
                            .updatedAt(exam.getUpdatedAt())
                            .build();
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public ExamAssemblyDTO getAssemblyById(Integer id, User loggedInUser) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avaliação não encontrada"));
        if (exam.getAuthor() == null || !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Você só pode visualizar suas próprias avaliações");
        }
        return toAssemblyDTO(exam);
    }

    @Transactional
    public ExamAssemblyDTO saveOrSubmitAssembly(Integer id, ExamAssemblyDTO payload, User loggedInUser) {
        if (payload == null || payload.getCourseId() == null || payload.getSubjectId() == null) {
            throw new BusinessException("Selecione o curso e a disciplina da avaliação.");
        }

        BigDecimal maxScore = payload.getMaxScore() != null
                ? payload.getMaxScore().setScale(2, RoundingMode.HALF_UP)
                : new BigDecimal("100.00");
        if (maxScore.compareTo(BigDecimal.ZERO) <= 0 || maxScore.compareTo(new BigDecimal("999.99")) > 0) {
            throw new BusinessException("A nota máxima da prova deve ser maior que zero e menor que 1000.");
        }

        ExamStatus targetStatus = payload.getStatus() == ExamStatus.SUBMITTED
                ? ExamStatus.SUBMITTED
                : ExamStatus.DRAFT;

        Exam exam;
        boolean wasAlreadySubmitted = false;
        boolean isResubmission = false;
        if (id != null) {
            exam = examRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Avaliação não encontrada"));
            if (exam.getAuthor() == null || !exam.getAuthor().getId().equals(loggedInUser.getId())) {
                throw new ForbiddenException("Apenas o autor pode editar esta avaliação");
            }
            if (exam.getStatus() == ExamStatus.SUBMITTED || exam.getStatus() == ExamStatus.APPROVED) {
                throw new BusinessException("Esta avaliação já foi enviada para bloqueio e não pode ser alterada.");
            }
            wasAlreadySubmitted = exam.getStatus() == ExamStatus.SUBMITTED;
            isResubmission = exam.getStatus() == ExamStatus.REJECTED && targetStatus == ExamStatus.SUBMITTED;
            examQuestionRepository.deleteByExamId(exam.getId());
            examQuestionRepository.flush();
        } else {
            exam = new Exam();
            exam.setAuthor(loggedInUser);
        }

        Course course = courseRepository.findById(payload.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Curso não encontrado"));
        Subject subject = subjectRepository.findById(payload.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));

        ExamDeadline deadline = null;
        if (payload.getDeadlineId() != null) {
            deadline = examDeadlineRepository.findById(payload.getDeadlineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Prazo de entrega não encontrado."));
            if (!deadline.getCourse().getId().equals(course.getId())) {
                throw new BusinessException("O prazo selecionado pertence a outro curso.");
            }
        }

        List<ExamAssemblyDTO.AssemblyQuestionItem> items = payload.getItems() != null
                ? payload.getItems()
                : List.of();

        Set<Integer> seenQuestionIds = new HashSet<>();
        BigDecimal totalScore = BigDecimal.ZERO;
        List<Question> resolvedQuestions = new ArrayList<>();

        for (ExamAssemblyDTO.AssemblyQuestionItem item : items) {
            if (item.getQuestionId() == null) {
                throw new BusinessException("Item da prova sem identificador de questão.");
            }
            if (!seenQuestionIds.add(item.getQuestionId())) {
                throw new BusinessException("A prova contém questões duplicadas.");
            }
            Question q = questionRepository.findById(item.getQuestionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Questão #" + item.getQuestionId() + " não encontrada."));
            BigDecimal pts = item.getScore() != null
                    ? item.getScore().setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            if (pts.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("A pontuação de uma questão não pode ser negativa.");
            }
            totalScore = totalScore.add(pts);
            resolvedQuestions.add(q);
        }

        if (targetStatus == ExamStatus.SUBMITTED) {
            if (items.isEmpty()) {
                throw new BusinessException("Adicione pelo menos uma questão antes de enviar à coordenação.");
            }
            if (totalScore.subtract(maxScore).abs().compareTo(new BigDecimal("0.01")) > 0) {
                throw new BusinessException(
                        "A soma das pontuações (" + totalScore + ") deve ser igual à nota máxima da prova (" + maxScore + ").");
            }
        }

        int mcqCount = (int) resolvedQuestions.stream()
                .filter(q -> q.getQuestionType() == QuestionType.MULTI_CHOICE
                        || q.getQuestionType() == QuestionType.MULTIPLE_ANSWER)
                .count();
        int openCount = resolvedQuestions.size() - mcqCount;

        exam.setCourse(course);
        exam.setSubject(subject);
        exam.setDeadline(deadline);
        exam.setCohort(payload.getCohort() != null ? payload.getCohort().trim() : "");
        exam.setShift(payload.getShift() != null ? payload.getShift().trim() : "");
        exam.setExamDate(parseTargetDate(payload.getTargetDate()));
        exam.setSemester(payload.getSemester() != null ? payload.getSemester() : 1);
        exam.setExamType(payload.getExamType() != null ? payload.getExamType() : ExamType.AV1);
        exam.setMaxScore(maxScore);
        exam.setValue(maxScore.setScale(0, RoundingMode.HALF_UP).intValue());
        exam.setMcqCount(mcqCount);
        exam.setOpenQuestionsCount(openCount);
        exam.setStatus(targetStatus);
        if (isResubmission) {
            int currentRev = exam.getRevisionCount() != null ? exam.getRevisionCount() : 0;
            exam.setRevisionCount(currentRev + 1);
        }

        Exam savedExam = examRepository.save(exam);

        int order = 1;
        for (int i = 0; i < items.size(); i++) {
            ExamAssemblyDTO.AssemblyQuestionItem item = items.get(i);
            Question question = resolvedQuestions.get(i);
            BigDecimal score = item.getScore() != null
                    ? item.getScore().setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            ExamQuestion eq = new ExamQuestion();
            eq.setId(new ExamQuestionId(savedExam.getId(), question.getId()));
            eq.setExam(savedExam);
            eq.setQuestion(question);
            eq.setQuestionOrder(order++);
            eq.setScore(score);
            examQuestionRepository.save(eq);
        }

        if (targetStatus == ExamStatus.SUBMITTED && !wasAlreadySubmitted) {
            goalService.recordContribution(loggedInUser, GoalActionType.CREATE_EXAM, savedExam.getSubject(), savedExam.getId());

            String actionUrl = "/coordinator/exams-review?courseId=" + course.getId() + "&examId=" + savedExam.getId();
            String examTypeLabel = savedExam.getExamType() != null ? savedExam.getExamType().name() : "AV1";
            String cohortLabel = savedExam.getCohort() != null && !savedExam.getCohort().isBlank()
                    ? savedExam.getCohort()
                    : "Turma Padrão";

            if (isResubmission) {
                int rev = savedExam.getRevisionCount() != null ? savedExam.getRevisionCount() : 1;
                notificationService.notifyCourseCoordinators(
                        course,
                        loggedInUser,
                        NotificationType.EXAM_RESUBMITTED,
                        "Prova #" + savedExam.getId() + " reenviada após ajustes (Rodada " + rev + ") — " + subject.getName(),
                        loggedInUser.getName() + " aplicou os ajustes solicitados na prova " + examTypeLabel + " (" + cohortLabel + ") e reenviou para revisão.",
                        actionUrl,
                        savedExam.getId()
                );
            } else {
                notificationService.notifyCourseCoordinators(
                        course,
                        loggedInUser,
                        NotificationType.EXAM_SUBMITTED,
                        "Nova prova #" + savedExam.getId() + " enviada para revisão — " + subject.getName(),
                        loggedInUser.getName() + " enviou a prova " + examTypeLabel + " (" + cohortLabel + ") com " + items.size() + " questão(ões) para revisão da coordenação.",
                        actionUrl,
                        savedExam.getId()
                );
            }
        }

        return toAssemblyDTO(savedExam);
    }

    private ZonedDateTime parseTargetDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim()).atStartOfDay(ZoneOffset.UTC);
        } catch (Exception ex) {
            return null;
        }
    }

    private ExamAssemblyDTO toAssemblyDTO(Exam exam) {
        List<ExamQuestion> eqs = examQuestionRepository.findAllByExamIdOrderByQuestionOrderAsc(exam.getId());
        List<ExamAssemblyDTO.AssemblyQuestionItem> items = eqs.stream()
                .map(eq -> ExamAssemblyDTO.AssemblyQuestionItem.builder()
                        .questionId(eq.getQuestion().getId())
                        .questionOrder(eq.getQuestionOrder())
                        .score(eq.getScore())
                        .question(toVaultQuestionDTO(eq.getQuestion()))
                        .build())
                .toList();

        BigDecimal maxScore = exam.getMaxScore() != null
                ? exam.getMaxScore()
                : BigDecimal.valueOf(exam.getValue() != null ? exam.getValue() : 100);

        String targetDate = exam.getExamDate() != null
                ? exam.getExamDate().toLocalDate().toString()
                : "";

        return ExamAssemblyDTO.builder()
                .id(exam.getId())
                .courseId(exam.getCourse() != null ? exam.getCourse().getId() : null)
                .courseName(exam.getCourse() != null ? exam.getCourse().getName() : null)
                .subjectId(exam.getSubject() != null ? exam.getSubject().getId() : null)
                .subjectName(exam.getSubject() != null ? exam.getSubject().getName() : null)
                .cohort(exam.getCohort() != null ? exam.getCohort() : "")
                .shift(exam.getShift() != null ? exam.getShift() : "")
                .targetDate(targetDate)
                .semester(exam.getSemester())
                .examType(exam.getExamType())
                .status(exam.getStatus() != null ? exam.getStatus() : ExamStatus.DRAFT)
                .maxScore(maxScore)
                .deadlineId(exam.getDeadline() != null ? exam.getDeadline().getId() : null)
                .deadlineTitle(exam.getDeadline() != null ? exam.getDeadline().getTitle() : null)
                .deadlineDueAt(exam.getDeadline() != null ? exam.getDeadline().getDueAt() : null)
                .reviewFeedback(exam.getReviewFeedback())
                .reviewedByName(exam.getReviewedBy() != null ? exam.getReviewedBy().getName() : null)
                .reviewedAt(exam.getReviewedAt())
                .approvedAt(exam.getApprovedAt())
                .revisionCount(exam.getRevisionCount() != null ? exam.getRevisionCount() : 0)
                .items(items)
                .updatedAt(exam.getUpdatedAt())
                .build();
    }

    private ExamVaultQuestionDTO toVaultQuestionDTO(Question q) {
        String title = q.getTitle() != null && !q.getTitle().isBlank()
                ? q.getTitle()
                : summarize(q.getEnunciation(), 90);
        String summary = summarize(q.getEnunciation(), 180);

        List<String> subtopics = q.getSubtopics() != null
                ? q.getSubtopics().stream().map(Subtopic::getName).sorted().toList()
                : List.of();

        long usedCount = examQuestionRepository.countByQuestionId(q.getId());

        List<ExamVaultQuestionDTO.AlternativeItem> alternatives = alternativeRepository
                .findAllByQuestionIdOrderByDisplayOrderAscIdAsc(q.getId())
                .stream()
                .map(alt -> ExamVaultQuestionDTO.AlternativeItem.builder()
                        .label(alt.getLabel() != null ? alt.getLabel() : "")
                        .expression(alt.getContent() != null ? alt.getContent() : "")
                        .isCorrect(Boolean.TRUE.equals(alt.getCorrect()))
                        .build())
                .toList();

        List<ExamVaultQuestionDTO.AttachmentItem> attachments = attachmentRepository
                .findAllByQuestionIdOrderByDisplayOrderAscIdAsc(q.getId())
                .stream()
                .map(att -> ExamVaultQuestionDTO.AttachmentItem.builder()
                        .clientId(att.getClientId())
                        .fileName(att.getFileName())
                        .caption(att.getCaption() != null ? att.getCaption() : "")
                        .url(att.getUrl())
                        .build())
                .toList();

        return ExamVaultQuestionDTO.builder()
                .id(q.getId())
                .uid("#Q-" + String.format("%04d", q.getId()))
                .title(title)
                .summary(summary)
                .stem(q.getEnunciation() != null ? q.getEnunciation() : "")
                .subjectId(q.getSubject() != null ? q.getSubject().getId() : null)
                .subjectName(q.getSubject() != null ? q.getSubject().getName() : null)
                .format(toFrontendFormat(q.getQuestionType()))
                .difficulty(q.getQuestionDifficulty() != null ? q.getQuestionDifficulty().name().toLowerCase() : "medium")
                .bloomLevel(q.getBloomLevel() != null ? q.getBloomLevel().name().toLowerCase() : "remember")
                .status(q.getQuestionStatus() != null ? q.getQuestionStatus().name().toLowerCase() : "await_revision")
                .subtopics(subtopics)
                .alternatives(alternatives)
                .attachments(attachments)
                .numericalUnit(q.getNumericalUnit())
                .usedInExamsCount(usedCount)
                .authorName(q.getAuthor() != null ? q.getAuthor().getName() : "Docente")
                .updatedAt(q.getUpdatedAt())
                .build();
    }

    private String summarize(String text, int maxLen) {
        if (text == null || text.isBlank()) {
            return "Sem enunciado resumido.";
        }
        String singleLine = text.replaceAll("\\s+", " ").trim();
        return singleLine.length() > maxLen ? singleLine.substring(0, maxLen - 1) + "…" : singleLine;
    }

    private String toFrontendFormat(QuestionType type) {
        if (type == null) return "single-choice";
        return switch (type) {
            case MULTI_CHOICE -> "single-choice";
            case MULTIPLE_ANSWER -> "multi-select";
            case PARAGRAPH -> "free-proof";
            case NUMERICAL -> "numerical";
            default -> "single-choice";
        };
    }

    // -------------------------------------------------------------------------
    // Rotas legadas
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<ExamDTO> findAll(Pageable pageable, User loggedInUser) {
        return examRepository.findAllByAuthorId(loggedInUser.getId(), pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public ExamDTO findById(Integer id, User loggedInUser) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avaliação não encontrada"));
        if (exam.getAuthor() == null || !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Você só pode visualizar suas próprias avaliações");
        }
        return toDTO(exam);
    }

    @Transactional
    public ExamDTO create(ExamDTO dto, User loggedInUser) {
        Exam exam = new Exam();
        exam.setAuthor(loggedInUser);
        Exam savedExam = saveOrUpdateEntity(exam, dto);
        goalService.recordContribution(loggedInUser, GoalActionType.CREATE_EXAM, savedExam.getSubject(), savedExam.getId());
        return toDTO(savedExam);
    }

    @Transactional
    public ExamDTO update(Integer id, ExamDTO dto, User loggedInUser) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avaliação não encontrada"));
        if (exam.getAuthor() == null || !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Apenas o autor pode editar esta avaliação");
        }

        examQuestionRepository.deleteByExamId(exam.getId());
        examQuestionRepository.flush();

        Exam savedExam = saveOrUpdateEntity(exam, dto);
        return toDTO(savedExam);
    }

    @Transactional
    public void delete(Integer id, User loggedInUser) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avaliação não encontrada"));
        if (exam.getAuthor() == null || !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Apenas o autor pode excluir esta avaliação");
        }
        examQuestionRepository.deleteByExamId(id);
        examRepository.delete(exam);
    }

    private Exam saveOrUpdateEntity(Exam exam, ExamDTO dto) {
        Course course = courseRepository.findById(dto.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Curso não encontrado"));
        Subject subject = subjectRepository.findById(dto.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));

        validateQuestions(dto);

        exam.setCourse(course);
        exam.setSubject(subject);
        exam.setExamType(dto.getType());
        exam.setSemester(dto.getSemester());
        exam.setValue(dto.getValue());
        exam.setMcqCount(dto.getMcqCount());
        exam.setOpenQuestionsCount(dto.getOpenQuestionsCount());

        Exam savedExam = examRepository.save(exam);

        if (dto.getQuestionIds() != null && !dto.getQuestionIds().isEmpty()) {
            int order = 1;
            for (Integer qId : dto.getQuestionIds()) {
                ExamQuestion eq = new ExamQuestion();
                eq.setId(new ExamQuestionId(savedExam.getId(), qId));
                eq.setExam(savedExam);
                eq.setQuestion(questionRepository.getReferenceById(qId));
                eq.setQuestionOrder(order++);
                eq.setScore(BigDecimal.ONE);
                examQuestionRepository.save(eq);
            }
        }

        return savedExam;
    }

    private void validateQuestions(ExamDTO dto) {
        if (dto.getMcqCount() < 0 || dto.getOpenQuestionsCount() < 0) {
            throw new BusinessException("As contagens de questões não podem ser negativas");
        }

        if (dto.getQuestionIds() == null || dto.getQuestionIds().isEmpty()) {
            if (dto.getMcqCount() > 0 || dto.getOpenQuestionsCount() > 0) {
                throw new BusinessException("As questões devem ser informadas para corresponder às contagens");
            }
            return;
        }

        Set<Integer> uniqueIds = new HashSet<>(dto.getQuestionIds());
        if (uniqueIds.size() != dto.getQuestionIds().size()) {
            throw new BusinessException("A lista de questões contém IDs duplicados");
        }

        List<Question> questions = questionRepository.findAllById(dto.getQuestionIds());
        if (questions.size() != dto.getQuestionIds().size()) {
            throw new ResourceNotFoundException("Uma ou mais questões informadas não existem");
        }

        long mcqActual = questions.stream()
                .filter(q -> q.getQuestionType() == QuestionType.MULTI_CHOICE
                        || q.getQuestionType() == QuestionType.MULTIPLE_ANSWER)
                .count();

        long openActual = questions.size() - mcqActual;

        if (mcqActual != dto.getMcqCount()) {
            throw new BusinessException(
                    "A quantidade de questões objetivas (" + mcqActual + ") não corresponde ao configurado (" + dto.getMcqCount() + ")");
        }

        if (openActual != dto.getOpenQuestionsCount()) {
            throw new BusinessException(
                    "A quantidade de questões discursivas (" + openActual + ") não corresponde ao configurado (" + dto.getOpenQuestionsCount() + ")");
        }
    }

    private ExamDTO toDTO(Exam exam) {
        ExamDTO dto = new ExamDTO();
        dto.setId(exam.getId());
        dto.setCourseId(exam.getCourse().getId());
        dto.setSubjectId(exam.getSubject().getId());
        dto.setType(exam.getExamType());
        dto.setSemester(exam.getSemester());
        dto.setValue(exam.getValue());
        dto.setMcqCount(exam.getMcqCount());
        dto.setOpenQuestionsCount(exam.getOpenQuestionsCount());

        List<ExamQuestion> eqs = examQuestionRepository.findAllByExamId(exam.getId());
        if (eqs != null) {
            dto.setQuestionIds(eqs.stream().map(eq -> eq.getQuestion().getId()).collect(Collectors.toList()));
        }

        return dto;
    }
}
