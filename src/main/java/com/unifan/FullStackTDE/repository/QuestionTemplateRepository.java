package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.QuestionTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionTemplateRepository extends JpaRepository<QuestionTemplate, Integer> {
    List<QuestionTemplate> findAllByAuthorIdOrderByUpdatedAtDesc(Integer authorId);
}
