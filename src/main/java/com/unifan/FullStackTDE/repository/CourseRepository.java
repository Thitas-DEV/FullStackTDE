package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Integer> {

    @Query("SELECT c FROM User u JOIN u.courses c WHERE u.id = :userId ORDER BY c.name ASC")
    List<Course> findAllByUserId(@Param("userId") Integer userId);

    List<Course> findAllByExamTemplateId(Integer examTemplateId);
}
