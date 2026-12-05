package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.QuestionAlternativeDTO;
import com.unifan.FullStackTDE.dto.QuestionDTO;
import com.unifan.FullStackTDE.dto.QuestionReviewDTO;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.exception.ForbiddenException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.QuestionDifficulty;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.model.enums.QuestionType;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class QuestionService {

    @Autowired
    private QuestionRepository questionRepository;
    @Autowired
    private QuestionAlternativeRepository alternativeRepository;
    @Autowired
    private SubjectRepository subjectRepository;
    @Autowired
    private MainTopicRepository mainTopicRepository;
    @Autowired
    private SubtopicRepository subtopicRepository;
    @Autowired
    private ExamQuestionRepository examQuestionRepository;
    @Autowired
    private GoalService goalService;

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

        boolean isAdmin = hasRole(loggedInUser, "ROLE_ADMIN");
        boolean isAuthor = question.getAuthor() != null && question.getAuthor().getId().equals(loggedInUser.getId());

        if (!isAuthor && !isAdmin) {
            throw new ForbiddenException("Apenas o autor ou um administrador pode editar esta questão");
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

        question.setQuestionStatus(dto.getStatus());
        Question saved = questionRepository.save(question);
        goalService.recordContribution(loggedInUser, GoalActionType.REVIEW_QUESTION, saved.getSubject(), saved.getId());
        return toDTO(saved);
    }

    @Transactional
    public void delete(Integer id, User loggedInUser) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Questão não encontrada"));

        boolean isAdmin = hasRole(loggedInUser, "ROLE_ADMIN");
        boolean isAuthor = question.getAuthor() != null && question.getAuthor().getId().equals(loggedInUser.getId());

        if (!isAuthor && !isAdmin) {
            throw new ForbiddenException("Apenas o autor ou um administrador pode excluir esta questão");
        }

        if (examQuestionRepository.existsByQuestionId(id)) {
            throw new ConflictException("Não é possível excluir a questão porque ela está vinculada a uma avaliação");
        }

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

    private boolean hasRole(User user, String role) {
        return user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(role));
    }

    private QuestionDTO toDTO(Question question) {
        QuestionDTO dto = new QuestionDTO();
        dto.setId(question.getId());
        if (question.getAuthor() != null) {
            dto.setAuthorId(question.getAuthor().getId());
            dto.setAuthorName(question.getAuthor().getName());
        }
        dto.setSubjectId(question.getSubject().getId());
        dto.setMainTopicId(question.getMainTopic().getId());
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
