package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.ExamTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamTemplateRepository extends JpaRepository<ExamTemplate, Integer> {
    List<ExamTemplate> findAllByOrderByUniversityDefaultDescNameAsc();

    List<ExamTemplate> findAllByActiveTrueOrderByUniversityDefaultDescNameAsc();

    Optional<ExamTemplate> findByUniversityDefaultTrue();

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Integer id);
}
