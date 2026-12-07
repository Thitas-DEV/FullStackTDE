package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.CourseSubject;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseSubjectRepository extends JpaRepository<CourseSubject, Integer> {

    @EntityGraph(attributePaths = {"course", "subject"})
    List<CourseSubject> findAllByOrderByCourseNameAscSubjectNameAsc();

    @EntityGraph(attributePaths = "subject")
    List<CourseSubject> findAllByCourseIdOrderBySubjectNameAsc(Integer courseId);

    boolean existsByCourseIdAndSubjectId(Integer courseId, Integer subjectId);

    Optional<CourseSubject> findByCourseIdAndSubjectId(Integer courseId, Integer subjectId);
}
