package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.CalendarMonthResponseDTO;
import com.unifan.FullStackTDE.dto.ContributionRecordedResponseDTO;
import com.unifan.FullStackTDE.dto.GoalsSummaryResponseDTO;
import com.unifan.FullStackTDE.dto.LeaderboardEntryDTO;
import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.GoalActionType;
import com.unifan.FullStackTDE.model.enums.GoalPeriod;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @Mock
    private UserGoalRepository userGoalRepository;
    @Mock
    private UserContributionLogRepository contributionLogRepository;
    @Mock
    private UserStreakRepository userStreakRepository;
    @Mock
    private UserStreakFreezeRepository streakFreezeRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private QuestionRepository questionRepository;

    private User professor;
    private Subject dbSubject;

    @BeforeEach
    void setUp() {
        professor = User.builder()
                .id(10)
                .name("Thiago Professor")
                .email("professor@unifan.edu.br")
                .role(UserRole.PROFESSOR)
                .build();

        dbSubject = Subject.builder()
                .id(5)
                .name("Banco de Dados")
                .workload(60)
                .build();

        lenient().when(userRepository.findById(10)).thenReturn(Optional.of(professor));
        lenient().when(userGoalRepository.save(any(UserGoal.class))).thenAnswer(inv -> {
            UserGoal g = inv.getArgument(0);
            if (g.getId() == null) {
                g.setId(g.getActionType() == GoalActionType.CREATE_QUESTION ? 1L : 2L);
            }
            return g;
        });
        lenient().when(contributionLogRepository.save(any(UserContributionLog.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(userStreakRepository.save(any(UserStreak.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateBetween(anyInt(), any(), any(), any()))
                .thenReturn(List.of());
        lenient().when(contributionLogRepository.findAllByUserIdAndContributionDateBetween(anyInt(), any(), any()))
                .thenReturn(List.of());
        lenient().when(streakFreezeRepository.findAllByUserIdAndFreezeDateBetween(anyInt(), any(), any()))
                .thenReturn(List.of());
    }

    private GoalService createServiceAt(LocalDate date) {
        Instant instant = date.atTime(10, 0).atZone(ZONE).toInstant();
        return new GoalService(
                userGoalRepository,
                contributionLogRepository,
                userStreakRepository,
                streakFreezeRepository,
                userRepository,
                subjectRepository,
                questionRepository,
                Clock.fixed(instant, ZONE)
        );
    }

    @Test
    void shouldAutoGenerateTwoDailyGoalsWithUserSubjectAndFormatMissionText() {
        LocalDate today = LocalDate.of(2026, 12, 5);
        GoalService service = createServiceAt(today);

        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(10, GoalPeriod.DAILY, today))
                .thenReturn(List.of());
        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(eq(10), eq(GoalPeriod.WEEKLY), any()))
                .thenReturn(List.of());
        when(userRepository.findSubjectsByUserId(10)).thenReturn(List.of(dbSubject));
        when(questionRepository.existsBySubjectIdAndQuestionStatus(5, QuestionStatus.AWAIT_REVISION)).thenReturn(true);
        when(userStreakRepository.findByUserId(10)).thenReturn(Optional.empty());

        GoalsSummaryResponseDTO summary = service.getMyGoals(professor);

        assertNotNull(summary.getDailyGoal());
        assertEquals(2, summary.getDailyGoals().size());
        assertEquals("Banco de Dados", summary.getDailyGoal().getSubjectName());
        assertEquals("Revise 2 questões em Banco de Dados (0/2 concluídas)", summary.getDailyGoal().getMissionText());
        assertEquals(0, summary.getDailyGoal().getProgressPercent());
        assertEquals(2, summary.getWeeklyGoals().size());
        assertEquals(7, summary.getLast7Days().size());
        assertEquals(6, summary.getMilestones().size());
    }

    @Test
    void shouldFallbackToGeneralDailyGoalWhenUserHasNoSubjects() {
        LocalDate today = LocalDate.of(2026, 12, 5);
        GoalService service = createServiceAt(today);

        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(10, GoalPeriod.DAILY, today))
                .thenReturn(List.of());
        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(eq(10), eq(GoalPeriod.WEEKLY), any()))
                .thenReturn(List.of());
        when(userRepository.findSubjectsByUserId(10)).thenReturn(List.of());
        when(userStreakRepository.findByUserId(10)).thenReturn(Optional.empty());

        GoalsSummaryResponseDTO summary = service.getMyGoals(professor);

        assertNull(summary.getDailyGoal().getSubjectId());
        assertEquals("Revise 2 questões no banco acadêmico (0/2 concluídas)", summary.getDailyGoal().getMissionText());
    }

    @Test
    void shouldCompleteDailyGoalAndIncrementStreakOnSecondContribution() {
        LocalDate today = LocalDate.of(2026, 12, 5);
        GoalService service = createServiceAt(today);

        UserGoal createGoal = UserGoal.builder()
                .id(1L)
                .user(professor)
                .subject(dbSubject)
                .actionType(GoalActionType.CREATE_QUESTION)
                .period(GoalPeriod.DAILY)
                .title("Crie 1 questão em Banco de Dados")
                .targetCount(1)
                .currentCount(0)
                .goalDate(today)
                .completed(false)
                .createdAt(Instant.now())
                .build();

        UserGoal reviewGoal = UserGoal.builder()
                .id(2L)
                .user(professor)
                .subject(dbSubject)
                .actionType(GoalActionType.REVIEW_QUESTION)
                .period(GoalPeriod.DAILY)
                .title("Revise 2 questões em Banco de Dados")
                .targetCount(2)
                .currentCount(0)
                .goalDate(today)
                .completed(false)
                .createdAt(Instant.now())
                .build();

        UserStreak streak = UserStreak.builder()
                .id(1L)
                .user(professor)
                .currentStreak(0)
                .longestStreak(0)
                .totalDailyGoalsCompleted(0)
                .totalContributions(0)
                .build();

        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(10, GoalPeriod.DAILY, today))
                .thenReturn(List.of(createGoal, reviewGoal));
        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(eq(10), eq(GoalPeriod.WEEKLY), any()))
                .thenReturn(List.of());
        when(userStreakRepository.findByUserId(10)).thenReturn(Optional.of(streak));

        ContributionRecordedResponseDTO first = service.recordContribution(professor, GoalActionType.REVIEW_QUESTION, dbSubject, 101);
        assertTrue(first.isContributionRecorded());
        assertFalse(first.isDailyGoalCompletedNow());
        assertEquals(1, first.getSummary().getDailyGoal().getCurrentCount());
        assertEquals(0, first.getSummary().getStreak().getCurrentDays());

        ContributionRecordedResponseDTO second = service.recordContribution(professor, GoalActionType.REVIEW_QUESTION, dbSubject, 102);
        assertTrue(second.isContributionRecorded());
        assertTrue(second.isDailyGoalCompletedNow());
        assertTrue(second.getSummary().getDailyGoal().isCompleted());
        assertEquals(2, second.getSummary().getDailyGoal().getCurrentCount());
        assertEquals(1, second.getSummary().getStreak().getCurrentDays());
        assertEquals(1, second.getSummary().getStreak().getLongestDays());
    }

    @Test
    void shouldIgnoreDuplicateContributionForSameReferenceOnSameDay() {
        LocalDate today = LocalDate.of(2026, 12, 5);
        GoalService service = createServiceAt(today);

        UserGoal reviewGoal = UserGoal.builder()
                .id(2L)
                .user(professor)
                .actionType(GoalActionType.REVIEW_QUESTION)
                .period(GoalPeriod.DAILY)
                .title("Revise 2 questões no banco acadêmico")
                .targetCount(2)
                .currentCount(1)
                .goalDate(today)
                .completed(false)
                .createdAt(Instant.now())
                .build();

        when(contributionLogRepository.existsByUserIdAndActionTypeAndReferenceIdAndContributionDate(
                10, GoalActionType.REVIEW_QUESTION, 99, today)).thenReturn(true);
        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(10, GoalPeriod.DAILY, today))
                .thenReturn(List.of(reviewGoal));
        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(eq(10), eq(GoalPeriod.WEEKLY), any()))
                .thenReturn(List.of());
        when(userStreakRepository.findByUserId(10)).thenReturn(Optional.empty());

        ContributionRecordedResponseDTO result = service.recordContribution(professor, GoalActionType.REVIEW_QUESTION, null, 99);

        assertFalse(result.isContributionRecorded());
        assertEquals(1, result.getSummary().getDailyGoal().getCurrentCount());
        verify(contributionLogRepository, never()).save(any());
    }

    @Test
    void shouldContinueStreakWhenCompletingNextDayAndResetAfterGap() {
        LocalDate day2 = LocalDate.of(2026, 12, 6);
        GoalService serviceDay2 = createServiceAt(day2);

        UserGoal goalDay2 = UserGoal.builder()
                .id(2L)
                .user(professor)
                .actionType(GoalActionType.REVIEW_QUESTION)
                .period(GoalPeriod.DAILY)
                .title("Revise 1 questão no banco acadêmico")
                .targetCount(1)
                .currentCount(0)
                .goalDate(day2)
                .completed(false)
                .createdAt(Instant.now())
                .build();

        UserStreak streak = UserStreak.builder()
                .id(1L)
                .user(professor)
                .currentStreak(1)
                .longestStreak(1)
                .lastCompletedDate(LocalDate.of(2026, 12, 5))
                .currentStreakStartDate(LocalDate.of(2026, 12, 5))
                .totalDailyGoalsCompleted(1)
                .totalContributions(2)
                .build();

        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(10, GoalPeriod.DAILY, day2))
                .thenReturn(List.of(goalDay2));
        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(eq(10), eq(GoalPeriod.WEEKLY), any()))
                .thenReturn(List.of());
        when(userStreakRepository.findByUserId(10)).thenReturn(Optional.of(streak));

        ContributionRecordedResponseDTO day2Response = serviceDay2.recordContribution(professor, GoalActionType.REVIEW_QUESTION, null, 201);
        assertEquals(2, day2Response.getSummary().getStreak().getCurrentDays());
        assertEquals(2, day2Response.getSummary().getStreak().getLongestDays());

        LocalDate day4 = LocalDate.of(2026, 12, 8);
        GoalService serviceDay4 = createServiceAt(day4);
        UserGoal goalDay4 = UserGoal.builder()
                .id(4L)
                .user(professor)
                .actionType(GoalActionType.REVIEW_QUESTION)
                .period(GoalPeriod.DAILY)
                .title("Revise 2 questões no banco acadêmico")
                .targetCount(2)
                .currentCount(0)
                .goalDate(day4)
                .completed(false)
                .createdAt(Instant.now())
                .build();

        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateOrderByIdAsc(10, GoalPeriod.DAILY, day4))
                .thenReturn(List.of(goalDay4));

        GoalsSummaryResponseDTO summaryAfterGap = serviceDay4.getMyGoals(professor);
        assertEquals(0, summaryAfterGap.getStreak().getCurrentDays());
        assertEquals(2, summaryAfterGap.getStreak().getLongestDays());
    }

    @Test
    void shouldBuildMonthlyCalendarWithDoneFrozenAndTodayStatuses() {
        LocalDate today = LocalDate.of(2026, 12, 5);
        GoalService service = createServiceAt(today);

        UserGoal dec3Done = UserGoal.builder()
                .goalDate(LocalDate.of(2026, 12, 3))
                .completed(true)
                .build();

        UserStreakFreeze dec4Freeze = UserStreakFreeze.builder()
                .user(professor)
                .freezeDate(LocalDate.of(2026, 12, 4))
                .build();

        when(userGoalRepository.findAllByUserIdAndPeriodAndGoalDateBetween(
                10, GoalPeriod.DAILY, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(dec3Done));
        when(streakFreezeRepository.findAllByUserIdAndFreezeDateBetween(
                10, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(dec4Freeze));

        CalendarMonthResponseDTO calendar = service.getMonthlyCalendar(professor, 2026, 12);

        assertEquals("Dez 2026", calendar.getLabel());
        assertEquals(31, calendar.getDays().size());
        assertEquals("done", calendar.getDays().get(2).getStatus());
        assertEquals("frozen", calendar.getDays().get(3).getStatus());
        assertEquals("today", calendar.getDays().get(4).getStatus());
        assertEquals("empty", calendar.getDays().get(0).getStatus());
    }

    @Test
    void shouldReturnLeaderboardSortedByEffectiveStreakWithCurrentUserHighlighted() {
        LocalDate today = LocalDate.of(2026, 12, 5);
        GoalService service = createServiceAt(today);

        Course engSoft = Course.builder().id(1).name("Eng. de Software").build();
        User ana = User.builder()
                .id(20)
                .name("Ana Clara")
                .email("ana.clara@unifan.edu.br")
                .role(UserRole.COORDENADOR)
                .courses(List.of(engSoft))
                .build();

        UserStreak anaStreak = UserStreak.builder()
                .user(ana)
                .currentStreak(8)
                .lastCompletedDate(today)
                .totalContributions(15)
                .build();

        UserStreak profStreak = UserStreak.builder()
                .user(professor)
                .currentStreak(3)
                .lastCompletedDate(today)
                .totalContributions(5)
                .build();

        when(userRepository.findAllByRoleInWithCourses(List.of(UserRole.PROFESSOR, UserRole.COORDENADOR)))
                .thenReturn(List.of(professor, ana));
        when(userStreakRepository.findAll()).thenReturn(List.of(profStreak, anaStreak));

        List<LeaderboardEntryDTO> board = service.getLeaderboard(professor, 5);

        assertEquals(2, board.size());
        assertEquals(1, board.get(0).getRank());
        assertEquals("@ana.clara", board.get(0).getHandle());
        assertEquals("Eng. de Software", board.get(0).getDepartment());
        assertFalse(board.get(0).isCurrentUser());

        assertEquals(2, board.get(1).getRank());
        assertEquals("@professor", board.get(1).getHandle());
        assertTrue(board.get(1).isCurrentUser());
    }
}
