package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.Question;
import com.unifan.FullStackTDE.model.enums.QuestionDifficulty;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Integer> {
    boolean existsByAuthorId(Integer authorId);

    boolean existsBySubjectIdAndQuestionStatus(Integer subjectId, QuestionStatus questionStatus);

    Page<Question> findAllBySubjectId(Integer subjectId, Pageable pageable);

    long countByAuthorId(Integer authorId);

    long countByAuthorIdAndQuestionStatus(Integer authorId, QuestionStatus questionStatus);

    List<Question> findAllByAuthorIdAndQuestionStatusOrderByUpdatedAtDesc(Integer authorId,
            QuestionStatus questionStatus);

    List<Question> findAllByQuestionStatusInOrderByUpdatedAtDesc(List<QuestionStatus> statuses);

    List<Question> findAllBySubjectIdAndQuestionStatusInOrderByUpdatedAtDesc(
            Integer subjectId, List<QuestionStatus> statuses);

    @Query("""
            SELECT q FROM Question q
            WHERE (:subjectId IS NULL OR q.subject.id = :subjectId)
              AND (:status IS NULL OR q.questionStatus = :status)
              AND (:difficulty IS NULL OR q.questionDifficulty = :difficulty)
            """)
    Page<Question> findAllByFilters(
            @Param("subjectId") Integer subjectId,
            @Param("status") QuestionStatus status,
            @Param("difficulty") QuestionDifficulty difficulty,
            Pageable pageable);
}
