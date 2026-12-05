package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.FacultyInvite;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface FacultyInviteRepository extends JpaRepository<FacultyInvite, Long> {

    @EntityGraph(attributePaths = {"course", "subject"})
    Optional<FacultyInvite> findByToken(String token);

    @EntityGraph(attributePaths = {"course", "subject"})
    List<FacultyInvite> findAllByCourseIdAndUsedFalseAndExpiresAtAfterOrderByCreatedAtDesc(
            Integer courseId,
            Instant now);

    Optional<FacultyInvite> findByIdAndCourseId(Long id, Integer courseId);

    boolean existsByCreatedById(Integer createdById);
}
