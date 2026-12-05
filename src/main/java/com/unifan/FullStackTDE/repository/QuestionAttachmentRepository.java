package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.QuestionAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionAttachmentRepository extends JpaRepository<QuestionAttachment, Integer> {
    List<QuestionAttachment> findAllByQuestionIdOrderByDisplayOrderAscIdAsc(Integer questionId);
    void deleteByQuestionId(Integer questionId);
}
