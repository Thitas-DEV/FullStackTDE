package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.*;
import com.unifan.FullStackTDE.exception.BusinessException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.GoalPeriod;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GoalService {

    private static final int DEFAULT_DAILY_CREATE_TARGET = 1;
    private static final int DEFAULT_DAILY_REVIEW_TARGET = 2;
    private static final int DEFAULT_WEEKLY_REVIEW_TARGET = 5;
    private static final int DEFAULT_WEEKLY_CREATE_TARGET = 3;

    private static final String[] PT_MONTHS = {
            "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
            "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    };

    private final UserGoalRepository userGoalRepository;
    private final UserContributionLogRepository contributionLogRepository;
    private final UserStreakRepository userStreakRepository;
    private final UserStreakFreezeRepository streakFreezeRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final QuestionRepository questionRepository;
    private final Clock clock;

    @Autowired
    public GoalService(
            UserGoalRepository userGoalRepository,
            UserContributionLogRepository contributionLogRepository,
            UserStreakRepository userStreakRepository,
            UserStreakFreezeRepository streakFreezeRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository,
            QuestionRepository questionRepository) {
        this(
                userGoalRepository,
                contributionLogRepository,
                userStreakRepository,
                streakFreezeRepository,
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
            UserStreakFreezeRepository streakFreezeRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository,
            QuestionRepository questionRepository,
            Clock clock) {
        this.userGoalRepository = userGoalRepository;
        this.contributionLogRepository = contributionLogRepository;
        this.userStreakRepository = userStreakRepository;
        this.streakFreezeRepository = streakFreezeRepository;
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

    @Transactional(readOnly = true)
    public CalendarMonthResponseDTO getMonthlyCalendar(User loggedInUser, Integer year, Integer month) {
        LocalDate today = LocalDate.now(clock);
        int targetYear = year != null ? year : today.getYear();
        int targetMonth = month != null ? month : today.getMonthValue();

        if (targetMonth < 1 || targetMonth > 12) {
            throw new BusinessException("Mês inválido: informe um valor entre 1 e 12");
        }
        if (targetYear < 2000 || targetYear > 2100) {
            throw new BusinessException("Ano inválido");
        }

        LocalDate firstDay = LocalDate.of(targetYear, targetMonth, 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
        Integer userId = loggedInUser.getId();

        Map<LocalDate, Boolean> completedByDate = userGoalRepository
                .findAllByUserIdAndPeriodAndGoalDateBetween(userId, GoalPeriod.DAILY, firstDay, lastDay)
                .stream()
                .collect(Collectors.toMap(
                        UserGoal::getGoalDate,
                        UserGoal::isCompleted,
                        (a, b) -> a || b
                ));

        Set<LocalDate> frozenDates = streakFreezeRepository
                .findAllByUserIdAndFreezeDateBetween(userId, firstDay, lastDay)
                .stream()
                .map(UserStreakFreeze::getFreezeDate)
                .collect(Collectors.toSet());

        Map<LocalDate, Long> countsByDate = contributionLogRepository
                .findAllByUserIdAndContributionDateBetween(userId, firstDay, lastDay)
                .stream()
                .collect(Collectors.groupingBy(UserContributionLog::getContributionDate, Collectors.counting()));

        List<CalendarDayDTO> days = new ArrayList<>(firstDay.lengthOfMonth());
        String monthShort = PT_MONTHS[targetMonth - 1];

        for (int dayNum = 1; dayNum <= firstDay.lengthOfMonth(); dayNum++) {
            LocalDate date = firstDay.withDayOfMonth(dayNum);
            long count = countsByDate.getOrDefault(date, 0L);
            boolean done = completedByDate.getOrDefault(date, false);
            boolean frozen = frozenDates.contains(date);
            String ddMmm = String.format("%02d %s", dayNum, monthShort);

            String status;
            String tooltip;
            if (done) {
                status = "done";
                tooltip = ddMmm + ": Sequência mantida! " + count + (count == 1 ? " contribuição" : " contribuições");
            } else if (frozen) {
                status = "frozen";
                tooltip = ddMmm + ": Congelamento usado! Sequência protegida";
            } else if (date.equals(today)) {
                status = "today";
                tooltip = ddMmm + ": Hoje! Conclua 1 missão diária para garantir o dia";
            } else {
                status = "empty";
                tooltip = count > 0
                        ? ddMmm + ": " + count + (count == 1 ? " contribuição parcial" : " contribuições parciais")
                        : null;
            }

            days.add(CalendarDayDTO.builder()
                    .day(dayNum)
                    .date(date)
                    .status(status)
                    .contributionsCount(count)
                    .tooltip(tooltip)
                    .build());
        }

        int firstDayOfWeek = firstDay.getDayOfWeek().getValue() % 7;

        return CalendarMonthResponseDTO.builder()
                .year(targetYear)
                .month(targetMonth)
                .label(monthShort + " " + targetYear)
                .firstDayOfWeek(firstDayOfWeek)
                .days(days)
                .build();
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDTO> getLeaderboard(User loggedInUser, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        LocalDate today = LocalDate.now(clock);

        List<User> faculty = userRepository.findAllByRoleInWithCourses(
                List.of(UserRole.PROFESSOR, UserRole.COORDENADOR));

        Map<Integer, UserStreak> streakByUserId = userStreakRepository.findAll().stream()
                .filter(s -> s.getUser() != null && s.getUser().getId() != null)
                .collect(Collectors.toMap(
                        s -> s.getUser().getId(),
                        s -> s,
                        (a, b) -> a
                ));

        record RankedUser(User user, int effectiveStreak, int totalContributions) {}

        List<RankedUser> ranked = faculty.stream()
                .map(u -> {
                    UserStreak s = streakByUserId.get(u.getId());
                    int effective = computeEffectiveStreakDays(u.getId(), s, today);
                    int totalContrib = s != null ? s.getTotalContributions() : 0;
                    return new RankedUser(u, effective, totalContrib);
                })
                .sorted(Comparator
                        .comparingInt(RankedUser::effectiveStreak).reversed()
                        .thenComparing(Comparator.comparingInt(RankedUser::totalContributions).reversed())
                        .thenComparing(ru -> ru.user().getName(), String.CASE_INSENSITIVE_ORDER))
                .limit(safeLimit)
                .toList();

        List<LeaderboardEntryDTO> result = new ArrayList<>(ranked.size());
        for (int i = 0; i < ranked.size(); i++) {
            RankedUser ru = ranked.get(i);
            User u = ru.user();
            String department = (u.getCourses() != null && !u.getCourses().isEmpty())
                    ? u.getCourses().get(0).getName()
                    : "Corpo Docente";

            result.add(LeaderboardEntryDTO.builder()
                    .rank(i + 1)
                    .userId(u.getId())
                    .name(u.getName())
                    .handle(buildHandle(u))
                    .department(department)
                    .initials(buildInitials(u.getName()))
                    .streakDays(ru.effectiveStreak())
                    .isCurrentUser(loggedInUser != null && u.getId().equals(loggedInUser.getId()))
                    .build());
        }
        return result;
    }

    @Transactional
    public ApiMessageResponse freezeDay(User loggedInUser, LocalDate date) {
        User user = resolveUser(loggedInUser);
        LocalDate targetDate = date != null ? date : LocalDate.now(clock);

        if (streakFreezeRepository.existsByUserIdAndFreezeDate(user.getId(), targetDate)) {
            return ApiMessageResponse.of("Este dia já está protegido por congelamento", targetDate);
        }

        UserStreakFreeze freeze = UserStreakFreeze.builder()
                .user(user)
                .freezeDate(targetDate)
                .createdAt(clock.instant())
                .build();
        streakFreezeRepository.save(freeze);

        return ApiMessageResponse.of("Congelamento registrado com sucesso", targetDate);
    }

    @Transactional
    public DailyGoalUpdateResponseDTO updateDailyTarget(User loggedInUser, UpdateDailyTargetDTO dto) {
        User user = resolveUser(loggedInUser);
        LocalDate today = LocalDate.now(clock);
        List<UserGoal> dailyGoals = ensureDailyGoals(user, today);

        GoalActionType targetActionType = dto.getActionType() != null
                ? dto.getActionType()
                : GoalActionType.REVIEW_QUESTION;

        UserGoal dailyGoal = dailyGoals.stream()
                .filter(g -> g.getActionType() == targetActionType)
                .findFirst()
                .orElseGet(() -> pickPrimaryDailyGoal(dailyGoals));

        if (dto.getActionType() != null && dailyGoal.getActionType() != dto.getActionType()) {
            boolean collision = dailyGoals.stream()
                    .anyMatch(g -> !g.getId().equals(dailyGoal.getId()) && g.getActionType() == dto.getActionType());
            if (!collision) {
                dailyGoal.setActionType(dto.getActionType());
            }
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

        List<UserGoal> dailyGoals = ensureDailyGoals(user, today);
        List<UserGoal> weeklyGoals = ensureWeeklyGoals(user, today);

        boolean dailyGoalCompletedNow = false;
        for (UserGoal dailyGoal : dailyGoals) {
            if (matchesDailyGoal(dailyGoal, actionType, subject)) {
                dailyGoal.setCurrentCount(dailyGoal.getCurrentCount() + 1);
                if (!dailyGoal.isCompleted() && dailyGoal.getCurrentCount() >= dailyGoal.getTargetCount()) {
                    markDailyGoalCompleted(dailyGoal, streak, today);
                    dailyGoalCompletedNow = true;
                }
                userGoalRepository.save(dailyGoal);
            }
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
        List<UserGoal> dailyGoals = ensureDailyGoals(user, today);
        List<UserGoal> weeklyGoals = ensureWeeklyGoals(user, today);
        UserStreak streak = userStreakRepository.findByUserId(user.getId()).orElse(null);

        UserGoal primaryDaily = pickPrimaryDailyGoal(dailyGoals);
        List<DailyHistoryItemDTO> last7Days = buildLast7Days(user.getId(), today);
        List<MilestoneDTO> milestones = buildMilestones(user.getId(), streak);

        return GoalsSummaryResponseDTO.builder()
                .dailyGoal(primaryDaily != null ? toGoalItemDTO(primaryDaily) : null)
                .dailyGoals(dailyGoals.stream().map(this::toGoalItemDTO).toList())
                .weeklyGoals(weeklyGoals.stream().map(this::toGoalItemDTO).toList())
                .streak(toStreakDTO(user.getId(), streak, today))
                .last7Days(last7Days)
                .milestones(milestones)
                .build();
    }

    private User resolveUser(User loggedInUser) {
        return userRepository.findById(loggedInUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }

    private List<UserGoal> ensureDailyGoals(User user, LocalDate today) {
        List<UserGoal> existing = userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(
                user.getId(), GoalPeriod.DAILY, today);

        boolean hasCreate = existing.stream().anyMatch(g -> g.getActionType() == GoalActionType.CREATE_QUESTION);
        boolean hasReview = existing.stream().anyMatch(g -> g.getActionType() == GoalActionType.REVIEW_QUESTION);

        if (hasCreate && hasReview) {
            return existing;
        }

        Subject chosenSubject = existing.stream()
                .map(UserGoal::getSubject)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseGet(() -> pickSubjectForDailyGoal(user.getId(), today));

        List<UserGoal> result = new ArrayList<>(existing);

        if (!hasCreate) {
            UserGoal dailyCreate = UserGoal.builder()
                    .user(user)
                    .subject(chosenSubject)
                    .actionType(GoalActionType.CREATE_QUESTION)
                    .period(GoalPeriod.DAILY)
                    .title(buildGoalTitle(GoalActionType.CREATE_QUESTION, DEFAULT_DAILY_CREATE_TARGET, chosenSubject, GoalPeriod.DAILY))
                    .targetCount(DEFAULT_DAILY_CREATE_TARGET)
                    .currentCount(0)
                    .goalDate(today)
                    .completed(false)
                    .createdAt(clock.instant())
                    .build();
            result.add(userGoalRepository.save(dailyCreate));
        }

        if (!hasReview) {
            UserGoal dailyReview = UserGoal.builder()
                    .user(user)
                    .subject(chosenSubject)
                    .actionType(GoalActionType.REVIEW_QUESTION)
                    .period(GoalPeriod.DAILY)
                    .title(buildGoalTitle(GoalActionType.REVIEW_QUESTION, DEFAULT_DAILY_REVIEW_TARGET, chosenSubject, GoalPeriod.DAILY))
                    .targetCount(DEFAULT_DAILY_REVIEW_TARGET)
                    .currentCount(0)
                    .goalDate(today)
                    .completed(false)
                    .createdAt(clock.instant())
                    .build();
            result.add(userGoalRepository.save(dailyReview));
        }

        return result;
    }

    private UserGoal pickPrimaryDailyGoal(List<UserGoal> dailyGoals) {
        return dailyGoals.stream()
                .filter(g -> g.getActionType() == GoalActionType.REVIEW_QUESTION)
                .findFirst()
                .orElse(dailyGoals.isEmpty() ? null : dailyGoals.get(0));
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
            boolean continues = isStreakContinuousUpTo(dailyGoal.getUser().getId(), lastCompleted, today);
            int nextStreak = continues ? streak.getCurrentStreak() + 1 : 1;

            streak.setCurrentStreak(nextStreak);
            if (!continues || streak.getCurrentStreakStartDate() == null) {
                streak.setCurrentStreakStartDate(today);
            }

            if (nextStreak > streak.getLongestStreak() || streak.getLongestStreakEndDate() == null) {
                streak.setLongestStreak(nextStreak);
                streak.setLongestStreakStartDate(streak.getCurrentStreakStartDate());
                streak.setLongestStreakEndDate(today);
            }
            streak.setLastCompletedDate(today);
            streak.setTotalDailyGoalsCompleted(streak.getTotalDailyGoalsCompleted() + 1);
        }
    }

    private boolean isStreakContinuousUpTo(Integer userId, LocalDate lastCompleted, LocalDate referenceDay) {
        if (lastCompleted == null) {
            return false;
        }
        if (lastCompleted.equals(referenceDay) || lastCompleted.equals(referenceDay.minusDays(1))) {
            return true;
        }
        if (lastCompleted.isAfter(referenceDay)) {
            return false;
        }

        LocalDate gapStart = lastCompleted.plusDays(1);
        LocalDate gapEnd = referenceDay.minusDays(1);
        Set<LocalDate> frozenDates = streakFreezeRepository
                .findAllByUserIdAndFreezeDateBetween(userId, gapStart, gapEnd)
                .stream()
                .map(UserStreakFreeze::getFreezeDate)
                .collect(Collectors.toSet());

        for (LocalDate d = gapStart; !d.isAfter(gapEnd); d = d.plusDays(1)) {
            if (!frozenDates.contains(d)) {
                return false;
            }
        }
        return true;
    }

    private int computeEffectiveStreakDays(Integer userId, UserStreak streak, LocalDate today) {
        if (streak == null || streak.getCurrentStreak() <= 0 || streak.getLastCompletedDate() == null) {
            return 0;
        }
        LocalDate lastDate = streak.getLastCompletedDate();
        if (today.equals(lastDate)) {
            return streak.getCurrentStreak();
        }
        return isStreakContinuousUpTo(userId, lastDate, today) ? streak.getCurrentStreak() : 0;
    }

    private StreakDTO toStreakDTO(Integer userId, UserStreak streak, LocalDate today) {
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        long weeklyActionsCount = contributionLogRepository
                .findAllByUserIdAndContributionDateBetween(userId, weekStart, today)
                .size();

        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        int activeDaysThisMonth = (int) userGoalRepository
                .findAllByUserIdAndPeriodAndGoalDateBetween(userId, GoalPeriod.DAILY, monthStart, monthEnd)
                .stream()
                .filter(UserGoal::isCompleted)
                .map(UserGoal::getGoalDate)
                .distinct()
                .count();

        if (streak == null) {
            return StreakDTO.builder()
                    .currentDays(0)
                    .longestDays(0)
                    .completedToday(false)
                    .lastCompletedDate(null)
                    .currentStreakStartDate(null)
                    .longestStreakStartDate(null)
                    .longestStreakEndDate(null)
                    .totalDailyGoalsCompleted(0)
                    .totalContributions(0)
                    .weeklyActionsCount(weeklyActionsCount)
                    .activeDaysThisMonth(activeDaysThisMonth)
                    .build();
        }

        int effectiveDays = computeEffectiveStreakDays(userId, streak, today);
        LocalDate lastDate = streak.getLastCompletedDate();

        return StreakDTO.builder()
                .currentDays(effectiveDays)
                .longestDays(streak.getLongestStreak())
                .completedToday(today.equals(lastDate))
                .lastCompletedDate(lastDate)
                .currentStreakStartDate(effectiveDays > 0 ? streak.getCurrentStreakStartDate() : null)
                .longestStreakStartDate(streak.getLongestStreakStartDate())
                .longestStreakEndDate(streak.getLongestStreakEndDate())
                .totalDailyGoalsCompleted(streak.getTotalDailyGoalsCompleted())
                .totalContributions(streak.getTotalContributions())
                .weeklyActionsCount(weeklyActionsCount)
                .activeDaysThisMonth(activeDaysThisMonth)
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

    private String buildHandle(User user) {
        if (user.getEmail() != null && user.getEmail().contains("@")) {
            return "@" + user.getEmail().substring(0, user.getEmail().indexOf('@'));
        }
        String sanitized = user.getName() != null
                ? user.getName().trim().toLowerCase().replaceAll("\\s+", "_")
                : "docente";
        return "@" + sanitized;
    }

    private String buildInitials(String name) {
        if (name == null || name.isBlank()) {
            return "PR";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            String p = parts[0].toUpperCase();
            return p.length() >= 2 ? p.substring(0, 2) : p;
        }
        char first = Character.toUpperCase(parts[0].charAt(0));
        char last = Character.toUpperCase(parts[parts.length - 1].charAt(0));
        return "" + first + last;
    }
}
