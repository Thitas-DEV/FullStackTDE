package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.Exam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Integer> {
    boolean existsByAuthorId(Integer authorId);
    Page<Exam> findAllByAuthorId(Integer authorId, Pageable pageable);
    List<Exam> findAllByAuthorIdOrderByUpdatedAtDesc(Integer authorId);
}
