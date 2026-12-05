package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.UserStreak;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserStreakRepository extends JpaRepository<UserStreak, Long> {
    Optional<UserStreak> findByUserId(Integer userId);

    void deleteByUserId(Integer userId);
}
