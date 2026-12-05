package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.UserContributionLog;
import com.unifan.FullStackTDE.model.enums.GoalActionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface UserContributionLogRepository extends JpaRepository<UserContributionLog, Long> {

    boolean existsByUserIdAndActionTypeAndReferenceIdAndContributionDate(
            Integer userId,
            GoalActionType actionType,
            Integer referenceId,
            LocalDate contributionDate);

    long countByUserIdAndActionType(Integer userId, GoalActionType actionType);

    List<UserContributionLog> findAllByUserIdAndContributionDateBetween(
            Integer userId,
            LocalDate startDate,
            LocalDate endDate);

    void deleteByUserId(Integer userId);
}
