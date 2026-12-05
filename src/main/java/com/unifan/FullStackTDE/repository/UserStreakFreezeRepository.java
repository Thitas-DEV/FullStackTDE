package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.UserStreakFreeze;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface UserStreakFreezeRepository extends JpaRepository<UserStreakFreeze, Long> {
    boolean existsByUserIdAndFreezeDate(Integer userId, LocalDate freezeDate);

    List<UserStreakFreeze> findAllByUserIdAndFreezeDateBetween(
            Integer userId,
            LocalDate startDate,
            LocalDate endDate);

    void deleteByUserId(Integer userId);
}
