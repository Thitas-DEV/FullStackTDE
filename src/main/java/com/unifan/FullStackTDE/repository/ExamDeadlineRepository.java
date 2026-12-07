package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.ExamDeadline;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamDeadlineRepository extends JpaRepository<ExamDeadline, Integer> {
    List<ExamDeadline> findAllByCourseIdOrderByDueAtAsc(Integer courseId);
    List<ExamDeadline> findAllByCourseIdAndActiveTrueOrderByDueAtAsc(Integer courseId);
    List<ExamDeadline> findAllByActiveTrueOrderByDueAtAsc();
}
