package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.ExamDTO;
import com.unifan.FullStackTDE.exception.BusinessException;
import com.unifan.FullStackTDE.exception.ForbiddenException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.QuestionType;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExamService {

    @Autowired
    private ExamRepository examRepository;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private SubjectRepository subjectRepository;
    @Autowired
    private QuestionRepository questionRepository;
    @Autowired
    private ExamQuestionRepository examQuestionRepository;
    @Autowired
    private GoalService goalService;

    @Transactional(readOnly = true)
    public Page<ExamDTO> findAll(Pageable pageable, User loggedInUser) {
        boolean isAdmin = hasRole(loggedInUser, "ROLE_ADMIN");
        if (isAdmin) {
            return examRepository.findAll(pageable).map(this::toDTO);
        } else {
            return examRepository.findAllByAuthorId(loggedInUser.getId(), pageable).map(this::toDTO);
        }
    }

    @Transactional(readOnly = true)
    public ExamDTO findById(Integer id, User loggedInUser) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avaliação não encontrada"));
        boolean isAdmin = hasRole(loggedInUser, "ROLE_ADMIN");
        if (!isAdmin && !exam.getAuthor().getId().equals(loggedInUser.getId())) {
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
        boolean isAdmin = hasRole(loggedInUser, "ROLE_ADMIN");
        if (!isAdmin && !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Apenas o autor ou um administrador pode editar esta avaliação");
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
        boolean isAdmin = hasRole(loggedInUser, "ROLE_ADMIN");
        if (!isAdmin && !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Apenas o autor ou um administrador pode excluir esta avaliação");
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

    private boolean hasRole(User user, String role) {
        return user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(role));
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
