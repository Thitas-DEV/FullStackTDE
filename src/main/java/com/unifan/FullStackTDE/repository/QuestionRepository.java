package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.Question;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Integer> {
    boolean existsByAuthorId(Integer authorId);

    Page<Question> findAllBySubjectId(Integer subjectId, Pageable pageable);

    long countByAuthorId(Integer authorId);
    long countByAuthorIdAndQuestionStatus(Integer authorId, QuestionStatus questionStatus);
}
