package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.QuestionAlternativeDTO;
import com.unifan.FullStackTDE.dto.QuestionDTO;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.QuestionType;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

    public Page<QuestionDTO> findAllBySubjectId(Integer subjectId, Pageable pageable, User loggedInUser) {
        // Regra: O usuário logado deve estar matriculado/associado à disciplina
        // Como não há associação de User <-> Subject no banco ainda, desativamos a checagem:
        // boolean isAssociated = loggedInUser.getSubjects().stream().anyMatch(s -> s.getId().equals(subjectId));
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        // if (!isAssociated && !isAdmin) {
        //    throw new RuntimeException("You are not associated with this subject to view its questions");
        // }
        
        return questionRepository.findAllBySubjectId(subjectId, pageable).map(this::toDTO);
    }

    public QuestionDTO findById(Integer id, User loggedInUser) {
        Question q = questionRepository.findById(id).orElseThrow(() -> new RuntimeException("Question not found"));
        // Extra check could be applied here if needed
        return toDTO(q);
    }

    @Transactional
    public QuestionDTO create(QuestionDTO dto, User loggedInUser) {
        // boolean isAssociated = loggedInUser.getSubjects().stream().anyMatch(s -> s.getId().equals(dto.getSubjectId()));
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        // if (!isAssociated && !isAdmin) {
        //    throw new RuntimeException("You cannot create a question for a subject you are not associated with");
        // }

        Question question = new Question();
        question.setAuthor(loggedInUser);
        
        return saveOrUpdate(question, dto);
    }

    @Transactional
    public QuestionDTO update(Integer id, QuestionDTO dto, User loggedInUser) {
        Question question = questionRepository.findById(id).orElseThrow(() -> new RuntimeException("Question not found"));
        
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isAuthor = question.getAuthor().getId().equals(loggedInUser.getId());
        
        if (!isAuthor && !isAdmin) {
            throw new RuntimeException("Only the author or an admin can edit this question");
        }
        
        // Limpar alternativas antigas se for múltipla escolha
        if (question.getQuestionType() == QuestionType.MULTI_CHOICE || question.getQuestionType() == QuestionType.MULTIPLE_ANSWER) {
            alternativeRepository.deleteByQuestionId(question.getId());
        }

        return saveOrUpdate(question, dto);
    }

    @Transactional
    public void delete(Integer id, User loggedInUser) {
        Question question = questionRepository.findById(id).orElseThrow(() -> new RuntimeException("Question not found"));
        
        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isAuthor = question.getAuthor().getId().equals(loggedInUser.getId());
        
        if (!isAuthor && !isAdmin) {
            throw new RuntimeException("Only the author or an admin can delete this question");
        }

        // Regra: Só pode deletar se não estiver em nenhuma avaliação
        if (examQuestionRepository.existsByQuestionId(id)) {
            throw new RuntimeException("Cannot delete question because it is used in an exam");
        }

        questionRepository.delete(question);
    }

    private QuestionDTO saveOrUpdate(Question question, QuestionDTO dto) {
        Subject subject = subjectRepository.findById(dto.getSubjectId()).orElseThrow(() -> new RuntimeException("Subject not found"));
        MainTopic mainTopic = mainTopicRepository.findById(dto.getMainTopicId()).orElseThrow(() -> new RuntimeException("MainTopic not found"));
        
        question.setSubject(subject);
        question.setMainTopic(mainTopic);
        question.setQuestionType(dto.getQuestionType());
        question.setEnunciation(dto.getEnunciation());
        question.setQuestionStatus(dto.getQuestionStatus());
        question.setQuestionDifficulty(dto.getQuestionDifficulty());
        question.setQuestionExamModel(dto.getQuestionExamModel());

        if (dto.getSubtopicIds() != null && !dto.getSubtopicIds().isEmpty()) {
            List<Subtopic> subtopics = subtopicRepository.findAllById(dto.getSubtopicIds());
            question.setSubtopics(new HashSet<>(subtopics));
        }

        Question saved = questionRepository.save(question);

        if ((dto.getQuestionType() == QuestionType.MULTI_CHOICE || dto.getQuestionType() == QuestionType.MULTIPLE_ANSWER) 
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
        
        return toDTO(saved);
    }

    private QuestionDTO toDTO(Question question) {
        QuestionDTO dto = new QuestionDTO();
        dto.setId(question.getId());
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
        
        if (question.getQuestionType() == QuestionType.MULTI_CHOICE || question.getQuestionType() == QuestionType.MULTIPLE_ANSWER) {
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
