package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.QuestionAlternative;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionAlternativeRepository extends JpaRepository<QuestionAlternative, Integer> {
    void deleteByQuestionId(Integer questionId);
    List<QuestionAlternative> findAllByQuestionId(Integer questionId);
    List<QuestionAlternative> findAllByQuestionIdOrderByDisplayOrderAscIdAsc(Integer questionId);
}
