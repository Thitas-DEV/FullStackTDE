package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.*;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.GoalPeriod;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GoalService {

    private static final int DEFAULT_DAILY_TARGET = 2;
    private static final int DEFAULT_WEEKLY_REVIEW_TARGET = 5;
    private static final int DEFAULT_WEEKLY_CREATE_TARGET = 3;

    private final UserGoalRepository userGoalRepository;
    private final UserContributionLogRepository contributionLogRepository;
    private final UserStreakRepository userStreakRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final QuestionRepository questionRepository;
    private final Clock clock;

    @Autowired
    public GoalService(
            UserGoalRepository userGoalRepository,
            UserContributionLogRepository contributionLogRepository,
            UserStreakRepository userStreakRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository,
            QuestionRepository questionRepository) {
        this(
                userGoalRepository,
                contributionLogRepository,
                userStreakRepository,
                userRepository,
                subjectRepository,
                questionRepository,
                Clock.system(ZoneId.of("America/Sao_Paulo"))
        );
    }

    public GoalService(
            UserGoalRepository userGoalRepository,
            UserContributionLogRepository contributionLogRepository,
            UserStreakRepository userStreakRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository,
            QuestionRepository questionRepository,
            Clock clock) {
        this.userGoalRepository = userGoalRepository;
        this.contributionLogRepository = contributionLogRepository;
        this.userStreakRepository = userStreakRepository;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.questionRepository = questionRepository;
        this.clock = clock;
    }

    @Transactional
    public GoalsSummaryResponseDTO getMyGoals(User loggedInUser) {
        User user = resolveUser(loggedInUser);
        LocalDate today = LocalDate.now(clock);
        return buildSummary(user, today);
    }

    @Transactional(readOnly = true)
    public List<MilestoneDTO> getMilestones(User loggedInUser) {
        Integer userId = loggedInUser.getId();
        UserStreak streak = userStreakRepository.findByUserId(userId).orElse(null);
        return buildMilestones(userId, streak);
    }

    @Transactional
    public DailyGoalUpdateResponseDTO updateDailyTarget(User loggedInUser, UpdateDailyTargetDTO dto) {
        User user = resolveUser(loggedInUser);
        LocalDate today = LocalDate.now(clock);
        UserGoal dailyGoal = ensureDailyGoal(user, today);

        if (dto.getActionType() != null) {
            dailyGoal.setActionType(dto.getActionType());
        }
        if (dto.getSubjectId() != null) {
            if (dto.getSubjectId() <= 0) {
                dailyGoal.setSubject(null);
            } else {
                Subject subject = subjectRepository.findById(dto.getSubjectId())
                        .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
                dailyGoal.setSubject(subject);
            }
        }

        dailyGoal.setTargetCount(dto.getTargetCount());
        dailyGoal.setTitle(buildGoalTitle(dailyGoal.getActionType(), dailyGoal.getTargetCount(), dailyGoal.getSubject(), GoalPeriod.DAILY));

        if (dailyGoal.getCurrentCount() >= dailyGoal.getTargetCount() && !dailyGoal.isCompleted()) {
            UserStreak streak = ensureStreak(user);
            markDailyGoalCompleted(dailyGoal, streak, today);
            userStreakRepository.save(streak);
        } else if (dailyGoal.getCurrentCount() < dailyGoal.getTargetCount() && dailyGoal.isCompleted()) {
            dailyGoal.setCompleted(false);
            dailyGoal.setCompletedAt(null);
        }

        UserGoal saved = userGoalRepository.save(dailyGoal);
        return DailyGoalUpdateResponseDTO.builder()
                .message("Meta diária atualizada com sucesso")
                .dailyGoal(toGoalItemDTO(saved))
                .build();
    }

    @Transactional
    public ContributionRecordedResponseDTO recordContribution(User loggedInUser, RecordContributionDTO dto) {
        Subject subject = null;
        if (dto.getSubjectId() != null) {
            subject = subjectRepository.findById(dto.getSubjectId())
                    .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
        }
        return recordContribution(loggedInUser, dto.getActionType(), subject, dto.getReferenceId());
    }

    @Transactional
    public ContributionRecordedResponseDTO recordContribution(
            User loggedInUser,
            GoalActionType actionType,
            Subject subject,
            Integer referenceId) {
        User user = resolveUser(loggedInUser);
        LocalDate today = LocalDate.now(clock);

        if (referenceId != null && contributionLogRepository
                .existsByUserIdAndActionTypeAndReferenceIdAndContributionDate(
                        user.getId(), actionType, referenceId, today)) {
            return ContributionRecordedResponseDTO.builder()
                    .message("Contribuição já contabilizada hoje para este item")
                    .contributionRecorded(false)
                    .dailyGoalCompletedNow(false)
                    .summary(buildSummary(user, today))
                    .build();
        }

        Instant now = clock.instant();
        UserContributionLog log = UserContributionLog.builder()
                .user(user)
                .actionType(actionType)
                .subject(subject)
                .referenceId(referenceId)
                .contributionDate(today)
                .createdAt(now)
                .build();
        contributionLogRepository.save(log);

        UserStreak streak = ensureStreak(user);
        streak.setTotalContributions(streak.getTotalContributions() + 1);

        UserGoal dailyGoal = ensureDailyGoal(user, today);
        List<UserGoal> weeklyGoals = ensureWeeklyGoals(user, today);

        boolean dailyGoalCompletedNow = false;
        if (matchesDailyGoal(dailyGoal, actionType, subject)) {
            dailyGoal.setCurrentCount(dailyGoal.getCurrentCount() + 1);
            if (!dailyGoal.isCompleted() && dailyGoal.getCurrentCount() >= dailyGoal.getTargetCount()) {
                markDailyGoalCompleted(dailyGoal, streak, today);
                dailyGoalCompletedNow = true;
            }
            userGoalRepository.save(dailyGoal);
        }

        for (UserGoal weeklyGoal : weeklyGoals) {
            if (weeklyGoal.getActionType() == actionType) {
                weeklyGoal.setCurrentCount(weeklyGoal.getCurrentCount() + 1);
                if (!weeklyGoal.isCompleted() && weeklyGoal.getCurrentCount() >= weeklyGoal.getTargetCount()) {
                    weeklyGoal.setCompleted(true);
                    weeklyGoal.setCompletedAt(now);
                }
                userGoalRepository.save(weeklyGoal);
            }
        }

        userStreakRepository.save(streak);

        String message = dailyGoalCompletedNow
                ? "Contribuição registrada e meta diária concluída!"
                : "Contribuição registrada com sucesso";

        return ContributionRecordedResponseDTO.builder()
                .message(message)
                .contributionRecorded(true)
                .dailyGoalCompletedNow(dailyGoalCompletedNow)
                .summary(buildSummary(user, today))
                .build();
    }

    private GoalsSummaryResponseDTO buildSummary(User user, LocalDate today) {
        UserGoal dailyGoal = ensureDailyGoal(user, today);
        List<UserGoal> weeklyGoals = ensureWeeklyGoals(user, today);
        UserStreak streak = userStreakRepository.findByUserId(user.getId()).orElse(null);

        List<DailyHistoryItemDTO> last7Days = buildLast7Days(user.getId(), today);
        List<MilestoneDTO> milestones = buildMilestones(user.getId(), streak);

        return GoalsSummaryResponseDTO.builder()
                .dailyGoal(toGoalItemDTO(dailyGoal))
                .weeklyGoals(weeklyGoals.stream().map(this::toGoalItemDTO).toList())
                .streak(toStreakDTO(streak, today))
                .last7Days(last7Days)
                .milestones(milestones)
                .build();
    }

    private User resolveUser(User loggedInUser) {
        return userRepository.findById(loggedInUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }

    private UserGoal ensureDailyGoal(User user, LocalDate today) {
        return userGoalRepository.findFirstByUserIdAndPeriodAndGoalDateOrderByIdAsc(
                        user.getId(), GoalPeriod.DAILY, today)
                .orElseGet(() -> {
                    Subject chosenSubject = pickSubjectForDailyGoal(user.getId(), today);
                    String title = buildGoalTitle(GoalActionType.REVIEW_QUESTION, DEFAULT_DAILY_TARGET, chosenSubject, GoalPeriod.DAILY);
                    UserGoal goal = UserGoal.builder()
                            .user(user)
                            .subject(chosenSubject)
                            .actionType(GoalActionType.REVIEW_QUESTION)
                            .period(GoalPeriod.DAILY)
                            .title(title)
                            .targetCount(DEFAULT_DAILY_TARGET)
                            .currentCount(0)
                            .goalDate(today)
                            .completed(false)
                            .createdAt(clock.instant())
                            .build();
                    return userGoalRepository.save(goal);
                });
    }

    private List<UserGoal> ensureWeeklyGoals(User user, LocalDate today) {
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        List<UserGoal> existing = userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(
                user.getId(), GoalPeriod.WEEKLY, weekStart);

        boolean hasReview = existing.stream().anyMatch(g -> g.getActionType() == GoalActionType.REVIEW_QUESTION);
        boolean hasCreate = existing.stream().anyMatch(g -> g.getActionType() == GoalActionType.CREATE_QUESTION);

        List<UserGoal> result = new ArrayList<>(existing);
        if (!hasReview) {
            UserGoal weeklyReview = UserGoal.builder()
                    .user(user)
                    .actionType(GoalActionType.REVIEW_QUESTION)
                    .period(GoalPeriod.WEEKLY)
                    .title(buildGoalTitle(GoalActionType.REVIEW_QUESTION, DEFAULT_WEEKLY_REVIEW_TARGET, null, GoalPeriod.WEEKLY))
                    .targetCount(DEFAULT_WEEKLY_REVIEW_TARGET)
                    .currentCount(0)
                    .goalDate(weekStart)
                    .completed(false)
                    .createdAt(clock.instant())
                    .build();
            result.add(userGoalRepository.save(weeklyReview));
        }

        if (!hasCreate) {
            UserGoal weeklyCreate = UserGoal.builder()
                    .user(user)
                    .actionType(GoalActionType.CREATE_QUESTION)
                    .period(GoalPeriod.WEEKLY)
                    .title(buildGoalTitle(GoalActionType.CREATE_QUESTION, DEFAULT_WEEKLY_CREATE_TARGET, null, GoalPeriod.WEEKLY))
                    .targetCount(DEFAULT_WEEKLY_CREATE_TARGET)
                    .currentCount(0)
                    .goalDate(weekStart)
                    .completed(false)
                    .createdAt(clock.instant())
                    .build();
            result.add(userGoalRepository.save(weeklyCreate));
        }

        return result;
    }

    private Subject pickSubjectForDailyGoal(Integer userId, LocalDate today) {
        List<Subject> userSubjects = userRepository.findSubjectsByUserId(userId);
        if (userSubjects == null || userSubjects.isEmpty()) {
            return null;
        }
        for (Subject subject : userSubjects) {
            if (questionRepository.existsBySubjectIdAndQuestionStatus(subject.getId(), QuestionStatus.AWAIT_REVISION)) {
                return subject;
            }
        }
        int index = Math.floorMod(today.getDayOfYear() - 1, userSubjects.size());
        return userSubjects.get(index);
    }

    private boolean matchesDailyGoal(UserGoal dailyGoal, GoalActionType actionType, Subject subject) {
        if (dailyGoal.getActionType() != actionType) {
            return false;
        }
        if (dailyGoal.getSubject() == null) {
            return true;
        }
        return subject != null && dailyGoal.getSubject().getId().equals(subject.getId());
    }

    private UserStreak ensureStreak(User user) {
        return userStreakRepository.findByUserId(user.getId())
                .orElseGet(() -> UserStreak.builder()
                        .user(user)
                        .currentStreak(0)
                        .longestStreak(0)
                        .totalDailyGoalsCompleted(0)
                        .totalContributions(0)
                        .build());
    }

    private void markDailyGoalCompleted(UserGoal dailyGoal, UserStreak streak, LocalDate today) {
        dailyGoal.setCompleted(true);
        dailyGoal.setCompletedAt(clock.instant());

        LocalDate lastCompleted = streak.getLastCompletedDate();
        if (!today.equals(lastCompleted)) {
            int nextStreak = today.minusDays(1).equals(lastCompleted)
                    ? streak.getCurrentStreak() + 1
                    : 1;
            streak.setCurrentStreak(nextStreak);
            if (nextStreak > streak.getLongestStreak()) {
                streak.setLongestStreak(nextStreak);
            }
            streak.setLastCompletedDate(today);
            streak.setTotalDailyGoalsCompleted(streak.getTotalDailyGoalsCompleted() + 1);
        }
    }

    private StreakDTO toStreakDTO(UserStreak streak, LocalDate today) {
        if (streak == null) {
            return StreakDTO.builder()
                    .currentDays(0)
                    .longestDays(0)
                    .completedToday(false)
                    .lastCompletedDate(null)
                    .totalDailyGoalsCompleted(0)
                    .totalContributions(0)
                    .build();
        }
        LocalDate lastDate = streak.getLastCompletedDate();
        boolean active = today.equals(lastDate) || today.minusDays(1).equals(lastDate);
        int effectiveDays = active ? streak.getCurrentStreak() : 0;

        return StreakDTO.builder()
                .currentDays(effectiveDays)
                .longestDays(streak.getLongestStreak())
                .completedToday(today.equals(lastDate))
                .lastCompletedDate(lastDate)
                .totalDailyGoalsCompleted(streak.getTotalDailyGoalsCompleted())
                .totalContributions(streak.getTotalContributions())
                .build();
    }

    private List<DailyHistoryItemDTO> buildLast7Days(Integer userId, LocalDate today) {
        LocalDate start = today.minusDays(6);

        Map<LocalDate, Boolean> completedByDate = userGoalRepository
                .findAllByUserIdAndPeriodAndGoalDateBetween(userId, GoalPeriod.DAILY, start, today)
                .stream()
                .collect(Collectors.toMap(
                        UserGoal::getGoalDate,
                        UserGoal::isCompleted,
                        (a, b) -> a || b
                ));

        Map<LocalDate, Long> countsByDate = contributionLogRepository
                .findAllByUserIdAndContributionDateBetween(userId, start, today)
                .stream()
                .collect(Collectors.groupingBy(UserContributionLog::getContributionDate, Collectors.counting()));

        List<DailyHistoryItemDTO> history = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate day = start.plusDays(i);
            history.add(DailyHistoryItemDTO.builder()
                    .date(day)
                    .completed(completedByDate.getOrDefault(day, false))
                    .contributionsCount(countsByDate.getOrDefault(day, 0L))
                    .build());
        }
        return history;
    }

    private List<MilestoneDTO> buildMilestones(Integer userId, UserStreak streak) {
        int totalContributions = streak != null ? streak.getTotalContributions() : 0;
        int longestStreak = streak != null ? streak.getLongestStreak() : 0;
        int totalDailyCompleted = streak != null ? streak.getTotalDailyGoalsCompleted() : 0;
        int reviewedCount = (int) contributionLogRepository.countByUserIdAndActionType(userId, GoalActionType.REVIEW_QUESTION);
        int createdCount = (int) contributionLogRepository.countByUserIdAndActionType(userId, GoalActionType.CREATE_QUESTION);

        return List.of(
                buildMilestone("FIRST_CONTRIBUTION", "Primeira Contribuição",
                        "Realize sua primeira contribuição acadêmica no sistema",
                        totalContributions, 1),
                buildMilestone("STREAK_3_DAYS", "Ritmo Constante",
                        "Alcance uma sequência de 3 dias consecutivos",
                        longestStreak, 3),
                buildMilestone("STREAK_7_DAYS", "Semana Imparável",
                        "Alcance uma sequência de 7 dias consecutivos",
                        longestStreak, 7),
                buildMilestone("REVIEW_10_QUESTIONS", "Revisor Dedicado",
                        "Revise 10 questões no banco acadêmico",
                        reviewedCount, 10),
                buildMilestone("CREATE_10_QUESTIONS", "Autor Ativo",
                        "Cadastre 10 questões no banco acadêmico",
                        createdCount, 10),
                buildMilestone("COMPLETE_5_DAILY_GOALS", "Consistência Diária",
                        "Conclua 5 metas diárias de contribuição",
                        totalDailyCompleted, 5)
        );
    }

    private MilestoneDTO buildMilestone(String code, String title, String description, int current, int target) {
        int clamped = Math.min(current, target);
        int percent = target > 0 ? Math.min(100, Math.round((clamped * 100.0f) / target)) : 0;
        return MilestoneDTO.builder()
                .code(code)
                .title(title)
                .description(description)
                .current(current)
                .target(target)
                .progressPercent(percent)
                .unlocked(current >= target)
                .build();
    }

    private GoalItemDTO toGoalItemDTO(UserGoal goal) {
        int target = Math.max(1, goal.getTargetCount());
        int current = Math.max(0, goal.getCurrentCount());
        int progress = Math.min(100, Math.round((current * 100.0f) / target));
        String missionText = goal.getTitle() + " (" + current + "/" + target + " concluídas)";

        return GoalItemDTO.builder()
                .id(goal.getId())
                .title(goal.getTitle())
                .missionText(missionText)
                .actionType(goal.getActionType())
                .period(goal.getPeriod())
                .subjectId(goal.getSubject() != null ? goal.getSubject().getId() : null)
                .subjectName(goal.getSubject() != null ? goal.getSubject().getName() : null)
                .currentCount(current)
                .targetCount(target)
                .progressPercent(progress)
                .completed(goal.isCompleted())
                .goalDate(goal.getGoalDate())
                .completedAt(goal.getCompletedAt())
                .build();
    }

    private String buildGoalTitle(GoalActionType actionType, int targetCount, Subject subject, GoalPeriod period) {
        String verb = switch (actionType) {
            case REVIEW_QUESTION -> "Revise";
            case CREATE_QUESTION -> "Crie";
            case CREATE_EXAM -> "Monte";
        };
        String noun = switch (actionType) {
            case REVIEW_QUESTION, CREATE_QUESTION -> targetCount == 1 ? "questão" : "questões";
            case CREATE_EXAM -> targetCount == 1 ? "avaliação" : "avaliações";
        };
        String context;
        if (period == GoalPeriod.WEEKLY) {
            context = subject != null ? " em " + subject.getName() + " na semana" : " na semana";
        } else {
            context = subject != null ? " em " + subject.getName() : " no banco acadêmico";
        }
        return verb + " " + targetCount + " " + noun + context;
    }
}
