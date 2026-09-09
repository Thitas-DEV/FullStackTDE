package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.ExamDTO;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.QuestionType;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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

    public Page<ExamDTO> findAll(Pageable pageable, User loggedInUser) {
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return examRepository.findAll(pageable).map(this::toDTO);
        } else {
            return examRepository.findAllByAuthorId(loggedInUser.getId(), pageable).map(this::toDTO);
        }
    }

    public ExamDTO findById(Integer id, User loggedInUser) {
        Exam exam = examRepository.findById(id).orElseThrow(() -> new RuntimeException("Exam not found"));
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new RuntimeException("You can only view your own exams");
        }
        return toDTO(exam);
    }

    @Transactional
    public ExamDTO create(ExamDTO dto, User loggedInUser) {
        Exam exam = new Exam();
        exam.setAuthor(loggedInUser);
        return saveOrUpdate(exam, dto);
    }

    @Transactional
    public ExamDTO update(Integer id, ExamDTO dto, User loggedInUser) {
        Exam exam = examRepository.findById(id).orElseThrow(() -> new RuntimeException("Exam not found"));
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new RuntimeException("Only the author or an admin can edit this exam");
        }
        
        // Remove associações antigas
        examQuestionRepository.deleteByExamId(exam.getId());
        
        return saveOrUpdate(exam, dto);
    }

    @Transactional
    public void delete(Integer id, User loggedInUser) {
        Exam exam = examRepository.findById(id).orElseThrow(() -> new RuntimeException("Exam not found"));
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !exam.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new RuntimeException("Only the author or an admin can delete this exam");
        }
        examQuestionRepository.deleteByExamId(id);
        examRepository.delete(exam);
    }

    private ExamDTO saveOrUpdate(Exam exam, ExamDTO dto) {
        Course course = courseRepository.findById(dto.getCourseId()).orElseThrow(() -> new RuntimeException("Course not found"));
        Subject subject = subjectRepository.findById(dto.getSubjectId()).orElseThrow(() -> new RuntimeException("Subject not found"));

        exam.setCourse(course);
        exam.setSubject(subject);
        exam.setExamType(dto.getType());
        exam.setSemester(dto.getSemester());
        exam.setValue(dto.getValue());
        exam.setMcqCount(dto.getMcqCount());
        exam.setOpenQuestionsCount(dto.getOpenQuestionsCount());

        validateQuestions(dto);

        Exam savedExam = examRepository.save(exam);

        if (dto.getQuestionIds() != null) {
            for (Integer qId : dto.getQuestionIds()) {
                ExamQuestion eq = new ExamQuestion();
                ExamQuestionId eqId = new ExamQuestionId(savedExam.getId(), qId);
                eq.setId(eqId);
                eq.setExam(savedExam);
                
                Question q = new Question();
                q.setId(qId);
                eq.setQuestion(q);
                
                examQuestionRepository.save(eq);
            }
        }

        return toDTO(savedExam);
    }

    private void validateQuestions(ExamDTO dto) {
        if (dto.getQuestionIds() == null || dto.getQuestionIds().isEmpty()) {
            if (dto.getMcqCount() > 0 || dto.getOpenQuestionsCount() > 0) {
                throw new RuntimeException("Questions must be provided to match the counts");
            }
            return; // 0 de tudo, então tá ok (embora não faça muito sentido criar prova sem questão, tecnicamente bate)
        }

        List<Question> questions = questionRepository.findAllById(dto.getQuestionIds());
        
        if (questions.size() != dto.getQuestionIds().size()) {
            throw new RuntimeException("One or more questions provided do not exist");
        }

        long mcqActual = questions.stream()
                .filter(q -> q.getQuestionType() == QuestionType.MULTI_CHOICE || q.getQuestionType() == QuestionType.MULTIPLE_ANSWER)
                .count();

        long openActual = questions.size() - mcqActual; // Todas as outras contam como discursivas/abertas

        if (mcqActual != dto.getMcqCount()) {
            throw new RuntimeException("The number of MCQ questions provided (" + mcqActual + ") does not match the configured MCQ count (" + dto.getMcqCount() + ")");
        }

        if (openActual != dto.getOpenQuestionsCount()) {
            throw new RuntimeException("The number of Open questions provided (" + openActual + ") does not match the configured Open questions count (" + dto.getOpenQuestionsCount() + ")");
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

        List<ExamQuestion> examQuestions = examQuestionRepository.findAllByExamId(exam.getId());
        if (examQuestions != null) {
            dto.setQuestionIds(examQuestions.stream().map(eq -> eq.getQuestion().getId()).collect(Collectors.toList()));
        }

        return dto;
    }
}
