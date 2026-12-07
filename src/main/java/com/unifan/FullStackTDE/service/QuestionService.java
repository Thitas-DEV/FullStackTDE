package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.QuestionAlternativeDTO;
import com.unifan.FullStackTDE.dto.QuestionDTO;
import com.unifan.FullStackTDE.dto.QuestionDraftSummaryDTO;
import com.unifan.FullStackTDE.dto.QuestionReviewDTO;
import com.unifan.FullStackTDE.dto.QuestionStudioDTO;
import com.unifan.FullStackTDE.exception.BusinessException;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.exception.ForbiddenException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.*;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuestionService {

    @Autowired
    private QuestionRepository questionRepository;
    @Autowired
    private QuestionAlternativeRepository alternativeRepository;
    @Autowired
    private QuestionAttachmentRepository attachmentRepository;
    @Autowired
    private SubjectRepository subjectRepository;
    @Autowired
    private MainTopicRepository mainTopicRepository;
    @Autowired
    private SubtopicRepository subtopicRepository;
    @Autowired
    private ExamQuestionRepository examQuestionRepository;
    @Autowired
    private StorageService storageService;
    @Autowired
    private GoalService goalService;

    // -------------------------------------------------------------------------
    // Studio Draft & Submit (Zero-Loss Persistence)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<QuestionDraftSummaryDTO> listMyDrafts(User loggedInUser) {
        List<Question> drafts = questionRepository.findAllByAuthorIdAndQuestionStatusOrderByUpdatedAtDesc(
                loggedInUser.getId(), QuestionStatus.DRAFT);

        return drafts.stream().map(q -> {
            int attachmentCount = attachmentRepository.findAllByQuestionIdOrderByDisplayOrderAscIdAsc(q.getId()).size();
            return QuestionDraftSummaryDTO.builder()
                    .id(q.getId())
                    .title(q.getTitle() != null && !q.getTitle().isBlank() ? q.getTitle() : "Rascunho sem título")
                    .subjectName(q.getSubject() != null ? q.getSubject().getName() : null)
                    .format(toFrontendFormat(q.getQuestionType()))
                    .difficulty(toFrontendDifficulty(q.getQuestionDifficulty()))
                    .attachmentCount(attachmentCount)
                    .updatedAt(q.getUpdatedAt())
                    .build();
        }).toList();
    }

    @Transactional(readOnly = true)
    public QuestionStudioDTO getStudioQuestion(Integer id, User loggedInUser) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Questão não encontrada."));

        if (!question.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissão para acessar esta questão.");
        }

        return toStudioDTO(question);
    }

    @Transactional
    public QuestionStudioDTO saveDraft(Integer id, QuestionStudioDTO payload, User loggedInUser) {
        Question question = resolveOrCreateOwnedQuestion(id, loggedInUser, true);
        return persistStudioQuestion(question, payload, QuestionStatus.DRAFT);
    }

    @Transactional
    public QuestionStudioDTO submitFromStudio(Integer id, QuestionStudioDTO payload, User loggedInUser) {
        validateForSubmission(payload);
        Question question = resolveOrCreateOwnedQuestion(id, loggedInUser, true);
        QuestionStudioDTO result = persistStudioQuestion(question, payload, QuestionStatus.AWAIT_REVISION);
        if (question.getSubject() != null) {
            goalService.recordContribution(
                    loggedInUser,
                    GoalActionType.CREATE_QUESTION,
                    question.getSubject(),
                    result.getId()
            );
        }
        return result;
    }

    @Transactional
    public void deleteDraft(Integer id, User loggedInUser) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rascunho não encontrado."));

        if (!question.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissão para excluir este rascunho.");
        }

        if (question.getQuestionStatus() != QuestionStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Apenas rascunhos podem ser excluídos por esta rota.");
        }

        List<QuestionAttachment> attachments = attachmentRepository.findAllByQuestionIdOrderByDisplayOrderAscIdAsc(id);
        for (QuestionAttachment att : attachments) {
            storageService.deleteKeySilently(att.getStorageKey());
        }

        attachmentRepository.deleteByQuestionId(id);
        alternativeRepository.deleteByQuestionId(id);
        questionRepository.delete(question);
    }

    private Question resolveOrCreateOwnedQuestion(Integer id, User loggedInUser, boolean requireDraftIfExisting) {
        if (id == null) {
            Question q = new Question();
            q.setAuthor(loggedInUser);
            return q;
        }

        Question existing = questionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Questão não encontrada."));

        if (!existing.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você só pode editar suas próprias questões.");
        }

        if (requireDraftIfExisting && existing.getQuestionStatus() != QuestionStatus.DRAFT) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Esta questão já foi enviada para revisão e não pode ser sobrescrita como rascunho."
            );
        }

        return existing;
    }

    private void validateForSubmission(QuestionStudioDTO payload) {
        if (payload == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dados da questão são obrigatórios.");
        }
        if (payload.getSubjectId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione a disciplina antes de enviar.");
        }
        if (payload.getTitle() == null || payload.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o título da questão antes de enviar.");
        }
        if (payload.getStem() == null || payload.getStem().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escreva o enunciado da questão antes de enviar.");
        }

        QuestionType type = parseFormat(payload.getFormat());
        if (type == QuestionType.MULTI_CHOICE || type == QuestionType.MULTIPLE_ANSWER) {
            List<QuestionStudioDTO.AlternativePayload> alts = payload.getAlternatives();
            if (alts == null || alts.size() < 5) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Preencha todas as 5 alternativas (A–E).");
            }
            boolean hasEmpty = alts.stream().anyMatch(a -> a.getExpression() == null || a.getExpression().isBlank());
            if (hasEmpty) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Todas as alternativas devem ter conteúdo preenchido.");
            }
            long correctCount = alts.stream().filter(a -> Boolean.TRUE.equals(a.getIsCorrect())).count();
            if (type == QuestionType.MULTI_CHOICE && correctCount != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione exatamente 1 alternativa correta.");
            }
            if (type == QuestionType.MULTIPLE_ANSWER && correctCount < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione pelo menos 1 alternativa correta.");
            }
        } else if (type == QuestionType.PARAGRAPH) {
            if (payload.getFreeProof() == null
                    || payload.getFreeProof().getExpectedSolution() == null
                    || payload.getFreeProof().getExpectedSolution().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a solução esperada para a questão discursiva.");
            }
        } else if (type == QuestionType.NUMERICAL) {
            if (payload.getNumerical() == null
                    || payload.getNumerical().getExpectedValue() == null
                    || payload.getNumerical().getExpectedValue().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o valor numérico esperado.");
            }
        }
    }

    private QuestionStudioDTO persistStudioQuestion(Question question, QuestionStudioDTO dto, QuestionStatus targetStatus) {
        if (dto.getSubjectId() != null) {
            Subject subject = subjectRepository.findById(dto.getSubjectId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Disciplina não encontrada."));
            question.setSubject(subject);
        } else {
            question.setSubject(null);
        }

        question.setTitle(dto.getTitle() != null ? dto.getTitle().trim() : "");
        question.setEnunciation(dto.getStem() != null ? dto.getStem() : "");
        question.setBloomLevel(parseBloomLevel(dto.getBloomLevel()));
        question.setQuestionDifficulty(parseDifficulty(dto.getDifficulty()));
        question.setQuestionType(parseFormat(dto.getFormat()));
        question.setQuestionStatus(targetStatus);

        if (dto.getFreeProof() != null) {
            question.setExpectedSolution(dto.getFreeProof().getExpectedSolution());
            question.setGradingRubric(dto.getFreeProof().getGradingRubric());
        } else {
            question.setExpectedSolution("");
            question.setGradingRubric("");
        }

        if (dto.getNumerical() != null) {
            question.setNumericalExpectedValue(dto.getNumerical().getExpectedValue());
            question.setNumericalTolerance(dto.getNumerical().getTolerance());
            question.setNumericalUnit(dto.getNumerical().getUnit());
        } else {
            question.setNumericalExpectedValue("");
            question.setNumericalTolerance("");
            question.setNumericalUnit("");
        }

        if (dto.getSubtopicIds() != null && !dto.getSubtopicIds().isEmpty()) {
            List<Subtopic> foundSubtopics = subtopicRepository.findAllById(dto.getSubtopicIds());
            question.setSubtopics(new HashSet<>(foundSubtopics));
        } else {
            question.setSubtopics(new HashSet<>());
        }

        if (question.getMainTopic() == null) {
            mainTopicRepository.findAll().stream()
                    .findFirst()
                    .ifPresent(question::setMainTopic);
        }

        Question saved = questionRepository.save(question);

        // Always persist all alternatives (even when switching formats, so no data is ever lost)
        alternativeRepository.deleteByQuestionId(saved.getId());
        if (dto.getAlternatives() != null && !dto.getAlternatives().isEmpty()) {
            int order = 0;
            for (QuestionStudioDTO.AlternativePayload altDto : dto.getAlternatives()) {
                QuestionAlternative alt = QuestionAlternative.builder()
                        .question(saved)
                        .label(altDto.getLabel() != null ? altDto.getLabel() : String.valueOf((char) ('A' + order)))
                        .content(altDto.getExpression() != null ? altDto.getExpression() : "")
                        .rationale(altDto.getRationale() != null ? altDto.getRationale() : "")
                        .contentType(QuestionContentType.PARAGRAPH)
                        .correct(Boolean.TRUE.equals(altDto.getIsCorrect()))
                        .displayOrder(order++)
                        .build();
                alternativeRepository.save(alt);
            }
        }

        // Persist all uploaded attachments (with captions & clientId)
        attachmentRepository.deleteByQuestionId(saved.getId());
        if (dto.getAttachments() != null && !dto.getAttachments().isEmpty()) {
            int order = 0;
            for (QuestionStudioDTO.AttachmentPayload attDto : dto.getAttachments()) {
                if (attDto.getStorageKey() == null || attDto.getStorageKey().isBlank()
                        || attDto.getUrl() == null || attDto.getUrl().isBlank()) {
                    continue;
                }
                QuestionAttachment attachment = QuestionAttachment.builder()
                        .question(saved)
                        .clientId(attDto.getClientId() != null && !attDto.getClientId().isBlank()
                                ? attDto.getClientId()
                                : "att-" + order)
                        .fileName(attDto.getFileName() != null ? attDto.getFileName() : "anexo")
                        .contentType(attDto.getContentType() != null ? attDto.getContentType() : "image/png")
                        .sizeBytes(attDto.getSizeBytes() != null ? attDto.getSizeBytes() : 0L)
                        .caption(attDto.getCaption() != null ? attDto.getCaption() : "")
                        .storageKey(attDto.getStorageKey())
                        .url(attDto.getUrl())
                        .displayOrder(order++)
                        .build();
                attachmentRepository.save(attachment);
            }
        }

        return toStudioDTO(saved);
    }

    private QuestionStudioDTO toStudioDTO(Question question) {
        List<Integer> subtopicIds = question.getSubtopics() != null
                ? question.getSubtopics().stream().map(Subtopic::getId).sorted().toList()
                : List.of();

        List<QuestionStudioDTO.AlternativePayload> alternatives = alternativeRepository
                .findAllByQuestionIdOrderByDisplayOrderAscIdAsc(question.getId())
                .stream()
                .map(alt -> QuestionStudioDTO.AlternativePayload.builder()
                        .label(alt.getLabel())
                        .expression(alt.getContent())
                        .rationale(alt.getRationale() != null ? alt.getRationale() : "")
                        .isCorrect(Boolean.TRUE.equals(alt.getCorrect()))
                        .build())
                .toList();

        List<QuestionStudioDTO.AttachmentPayload> attachments = attachmentRepository
                .findAllByQuestionIdOrderByDisplayOrderAscIdAsc(question.getId())
                .stream()
                .map(att -> QuestionStudioDTO.AttachmentPayload.builder()
                        .clientId(att.getClientId())
                        .fileName(att.getFileName())
                        .contentType(att.getContentType())
                        .sizeBytes(att.getSizeBytes())
                        .caption(att.getCaption() != null ? att.getCaption() : "")
                        .storageKey(att.getStorageKey())
                        .url(att.getUrl())
                        .build())
                .toList();

        return QuestionStudioDTO.builder()
                .id(question.getId())
                .status(question.getQuestionStatus().name().toLowerCase())
                .title(question.getTitle() != null ? question.getTitle() : "")
                .stem(question.getEnunciation() != null ? question.getEnunciation() : "")
                .subjectId(question.getSubject() != null ? question.getSubject().getId() : null)
                .subjectName(question.getSubject() != null ? question.getSubject().getName() : null)
                .subtopicIds(subtopicIds)
                .bloomLevel(toFrontendBloom(question.getBloomLevel()))
                .difficulty(toFrontendDifficulty(question.getQuestionDifficulty()))
                .format(toFrontendFormat(question.getQuestionType()))
                .alternatives(alternatives)
                .freeProof(QuestionStudioDTO.FreeProofPayload.builder()
                        .expectedSolution(question.getExpectedSolution() != null ? question.getExpectedSolution() : "")
                        .gradingRubric(question.getGradingRubric() != null ? question.getGradingRubric() : "")
                        .build())
                .numerical(QuestionStudioDTO.NumericalPayload.builder()
                        .expectedValue(question.getNumericalExpectedValue() != null ? question.getNumericalExpectedValue() : "")
                        .tolerance(question.getNumericalTolerance() != null ? question.getNumericalTolerance() : "")
                        .unit(question.getNumericalUnit() != null ? question.getNumericalUnit() : "")
                        .build())
                .attachments(attachments)
                .createdAt(question.getCreatedAt())
                .updatedAt(question.getUpdatedAt())
                .build();
    }

    private BloomLevel parseBloomLevel(String value) {
        if (value == null || value.isBlank()) return BloomLevel.REMEMBER;
        try {
            return BloomLevel.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return BloomLevel.REMEMBER;
        }
    }

    private String toFrontendBloom(BloomLevel level) {
        return level != null ? level.name().toLowerCase() : "remember";
    }

    private QuestionDifficulty parseDifficulty(String value) {
        if (value == null || value.isBlank()) return QuestionDifficulty.MEDIUM;
        try {
            return QuestionDifficulty.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return QuestionDifficulty.MEDIUM;
        }
    }

    private String toFrontendDifficulty(QuestionDifficulty diff) {
        return diff != null ? diff.name().toLowerCase() : "medium";
    }

    private QuestionType parseFormat(String value) {
        if (value == null || value.isBlank()) return QuestionType.MULTI_CHOICE;
        return switch (value.trim().toLowerCase()) {
            case "single-choice", "multi_choice" -> QuestionType.MULTI_CHOICE;
            case "multi-select", "multiple_answer" -> QuestionType.MULTIPLE_ANSWER;
            case "free-proof", "paragraph" -> QuestionType.PARAGRAPH;
            case "numerical" -> QuestionType.NUMERICAL;
            default -> QuestionType.MULTI_CHOICE;
        };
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
    // Legacy CRUD & Revisão (compatível com ExamController e GoalService)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<QuestionDTO> findAll(
            Integer subjectId,
            QuestionStatus status,
            QuestionDifficulty difficulty,
            Pageable pageable) {
        return questionRepository.findAllByFilters(subjectId, status, difficulty, pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<QuestionDTO> findAllBySubjectId(Integer subjectId, Pageable pageable, User loggedInUser) {
        return questionRepository.findAllBySubjectId(subjectId, pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public QuestionDTO findById(Integer id, User loggedInUser) {
        Question q = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Questão não encontrada"));
        return toDTO(q);
    }

    @Transactional
    public QuestionDTO create(QuestionDTO dto, User loggedInUser) {
        if (dto.getQuestionStatus() == QuestionStatus.APPROVED) {
            throw new ForbiddenException("O autor não pode aprovar a própria questão. É necessário que outro professor ou coordenador realize a avaliação.");
        }
        Question question = new Question();
        question.setAuthor(loggedInUser);
        Question saved = saveOrUpdateEntity(question, dto);
        goalService.recordContribution(loggedInUser, GoalActionType.CREATE_QUESTION, saved.getSubject(), saved.getId());
        return toDTO(saved);
    }

    @Transactional
    public QuestionDTO update(Integer id, QuestionDTO dto, User loggedInUser) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Questão não encontrada"));

        boolean isAuthor = question.getAuthor() != null && question.getAuthor().getId().equals(loggedInUser.getId());
        if (!isAuthor) {
            throw new ForbiddenException("Apenas o autor pode editar esta questão");
        }
        if (dto.getQuestionStatus() == QuestionStatus.APPROVED && question.getQuestionStatus() != QuestionStatus.APPROVED) {
            throw new ForbiddenException("O autor não pode aprovar a própria questão. É necessário que outro professor ou coordenador realize a avaliação.");
        }

        if (question.getQuestionType() == QuestionType.MULTI_CHOICE
                || question.getQuestionType() == QuestionType.MULTIPLE_ANSWER) {
            alternativeRepository.deleteByQuestionId(question.getId());
            alternativeRepository.flush();
        }

        Question saved = saveOrUpdateEntity(question, dto);
        return toDTO(saved);
    }

    @Transactional
    public QuestionDTO review(Integer id, QuestionReviewDTO dto, User loggedInUser) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Questão não encontrada"));

        if (question.getAuthor() != null && question.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Um professor não pode aprovar ou avaliar a própria questão. É necessário que outro professor ou coordenador realize a avaliação.");
        }

        if (question.getQuestionStatus() == QuestionStatus.DRAFT) {
            throw new BusinessException("Rascunhos não podem ser avaliados antes de serem enviados para revisão.");
        }

        question.setQuestionStatus(dto.getStatus());
        Question saved = questionRepository.save(question);
        goalService.recordContribution(loggedInUser, GoalActionType.REVIEW_QUESTION, saved.getSubject(), saved.getId());
        return toDTO(saved);
    }

    @Transactional
    public void delete(Integer id, User loggedInUser) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Questão não encontrada"));

        boolean isAuthor = question.getAuthor() != null && question.getAuthor().getId().equals(loggedInUser.getId());
        if (!isAuthor) {
            throw new ForbiddenException("Apenas o autor pode excluir esta questão");
        }

        if (examQuestionRepository.existsByQuestionId(id)) {
            throw new ConflictException("Não é possível excluir a questão porque ela está vinculada a uma avaliação");
        }

        List<QuestionAttachment> attachments = attachmentRepository.findAllByQuestionIdOrderByDisplayOrderAscIdAsc(id);
        for (QuestionAttachment att : attachments) {
            storageService.deleteKeySilently(att.getStorageKey());
        }
        attachmentRepository.deleteByQuestionId(id);
        alternativeRepository.deleteByQuestionId(id);
        questionRepository.delete(question);
    }

    private Question saveOrUpdateEntity(Question question, QuestionDTO dto) {
        Subject subject = subjectRepository.findById(dto.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
        MainTopic mainTopic = mainTopicRepository.findById(dto.getMainTopicId())
                .orElseThrow(() -> new ResourceNotFoundException("Tópico principal não encontrado"));

        question.setSubject(subject);
        question.setMainTopic(mainTopic);
        question.setQuestionType(dto.getQuestionType());
        question.setEnunciation(dto.getEnunciation());
        question.setQuestionStatus(dto.getQuestionStatus());
        question.setQuestionDifficulty(dto.getQuestionDifficulty());
        question.setQuestionExamModel(dto.getQuestionExamModel());

        if (dto.getSubtopicIds() != null) {
            if (dto.getSubtopicIds().isEmpty()) {
                question.setSubtopics(new HashSet<>());
            } else {
                List<Subtopic> subtopics = subtopicRepository.findAllById(dto.getSubtopicIds());
                question.setSubtopics(new HashSet<>(subtopics));
            }
        }

        Question saved = questionRepository.save(question);

        if ((dto.getQuestionType() == QuestionType.MULTI_CHOICE
                || dto.getQuestionType() == QuestionType.MULTIPLE_ANSWER)
                && dto.getAlternatives() != null) {
            for (QuestionAlternativeDTO altDto : dto.getAlternatives()) {
                QuestionAlternative alt = new QuestionAlternative();
                alt.setQuestion(saved);
                alt.setContent(altDto.getContent());
                alt.setContentType(altDto.getContentType());
                alt.setCorrect(altDto.getCorrect());
                alternativeRepository.save(alt);
            }
        }

        return saved;
    }

    private QuestionDTO toDTO(Question question) {
        QuestionDTO dto = new QuestionDTO();
        dto.setId(question.getId());
        if (question.getAuthor() != null) {
            dto.setAuthorId(question.getAuthor().getId());
            dto.setAuthorName(question.getAuthor().getName());
        }
        dto.setSubjectId(question.getSubject() != null ? question.getSubject().getId() : null);
        dto.setMainTopicId(question.getMainTopic() != null ? question.getMainTopic().getId() : null);
        dto.setQuestionType(question.getQuestionType());
        dto.setEnunciation(question.getEnunciation());
        dto.setQuestionStatus(question.getQuestionStatus());
        dto.setQuestionDifficulty(question.getQuestionDifficulty());
        dto.setQuestionExamModel(question.getQuestionExamModel());

        if (question.getSubtopics() != null) {
            dto.setSubtopicIds(question.getSubtopics().stream().map(Subtopic::getId).collect(Collectors.toSet()));
        }

        if (question.getQuestionType() == QuestionType.MULTI_CHOICE
                || question.getQuestionType() == QuestionType.MULTIPLE_ANSWER) {
            List<QuestionAlternative> alternatives = alternativeRepository.findAllByQuestionId(question.getId());
            if (alternatives != null && !alternatives.isEmpty()) {
                List<QuestionAlternativeDTO> altDtos = alternatives.stream().map(alt -> {
                    QuestionAlternativeDTO altDto = new QuestionAlternativeDTO();
                    altDto.setId(alt.getId());
                    altDto.setContent(alt.getContent());
                    altDto.setContentType(alt.getContentType());
                    altDto.setCorrect(alt.getCorrect());
                    return altDto;
                }).collect(Collectors.toList());
                dto.setAlternatives(altDtos);
            }
        }

        return dto;
    }
}
