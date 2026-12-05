package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.UserGoal;
import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.GoalPeriod;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserGoalRepository extends JpaRepository<UserGoal, Long> {

    @EntityGraph(attributePaths = {"subject"})
    Optional<UserGoal> findFirstByUserIdAndPeriodAndGoalDateOrderByIdAsc(
            Integer userId,
            GoalPeriod period,
            LocalDate goalDate);

    @EntityGraph(attributePaths = {"subject"})
    List<UserGoal> findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(
            Integer userId,
            GoalPeriod period,
            LocalDate goalDate);

    @EntityGraph(attributePaths = {"subject"})
    Optional<UserGoal> findByUserIdAndPeriodAndActionTypeAndGoalDate(
            Integer userId,
            GoalPeriod period,
            GoalActionType actionType,
            LocalDate goalDate);

    List<UserGoal> findAllByUserIdAndPeriodAndGoalDateBetween(
            Integer userId,
            GoalPeriod period,
            LocalDate startDate,
            LocalDate endDate);

    void deleteByUserId(Integer userId);
}
