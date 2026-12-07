package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.ExamQuestion;
import com.unifan.FullStackTDE.model.ExamQuestionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, ExamQuestionId> {
    boolean existsByQuestionId(Integer questionId);
    long countByQuestionId(Integer questionId);
    void deleteByExamId(Integer examId);
    List<ExamQuestion> findAllByExamId(Integer examId);
    List<ExamQuestion> findAllByExamIdOrderByQuestionOrderAsc(Integer examId);
}
