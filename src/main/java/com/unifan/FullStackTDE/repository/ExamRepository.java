package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.Exam;
import com.unifan.FullStackTDE.model.enums.ExamStatus;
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
    List<Exam> findAllByCourseIdAndStatusInOrderByUpdatedAtDesc(Integer courseId, List<ExamStatus> statuses);
    List<Exam> findAllByDeadlineId(Integer deadlineId);
    long countByDeadlineIdAndStatusIn(Integer deadlineId, List<ExamStatus> statuses);
}
