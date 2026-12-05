package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.Subject;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    UserDetails findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByIdAndCoursesId(Integer userId, Integer courseId);

    List<User> findAllByRoleOrderByNameAsc(UserRole role);

    @Query("SELECT DISTINCT u FROM User u JOIN u.courses c LEFT JOIN FETCH u.subjects WHERE c.id = :courseId AND u.role = :role ORDER BY u.name ASC")
    List<User> findAllByCourseIdAndRoleWithSubjects(@Param("courseId") Integer courseId, @Param("role") UserRole role);

    @Query("SELECT s FROM User u JOIN u.subjects s WHERE u.id = :userId ORDER BY s.name ASC")
    List<Subject> findSubjectsByUserId(@Param("userId") Integer userId);

    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.courses WHERE u.role IN (:roles) ORDER BY u.name ASC")
    List<User> findAllByRoleInWithCourses(@Param("roles") List<UserRole> roles);
}
