package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.*;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/goals")
@PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping("/me")
    public ResponseEntity<GoalsSummaryResponseDTO> getMyGoals(@AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(goalService.getMyGoals(loggedInUser));
    }

    @PutMapping("/me/daily-target")
    public ResponseEntity<DailyGoalUpdateResponseDTO> updateDailyTarget(
            @RequestBody @Valid UpdateDailyTargetDTO dto,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(goalService.updateDailyTarget(loggedInUser, dto));
    }

    @PostMapping("/me/contributions")
    public ResponseEntity<ContributionRecordedResponseDTO> recordContribution(
            @RequestBody @Valid RecordContributionDTO dto,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(goalService.recordContribution(loggedInUser, dto));
    }

    @GetMapping("/milestones")
    public ResponseEntity<List<MilestoneDTO>> getMilestones(@AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(goalService.getMilestones(loggedInUser));
    }

    @GetMapping("/calendar")
    public ResponseEntity<CalendarMonthResponseDTO> getMonthlyCalendar(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(goalService.getMonthlyCalendar(loggedInUser, year, month));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<LeaderboardEntryDTO>> getLeaderboard(
            @RequestParam(defaultValue = "5") int limit,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(goalService.getLeaderboard(loggedInUser, limit));
    }

    @PostMapping("/me/freeze")
    public ResponseEntity<ApiMessageResponse> freezeToday(
            @RequestParam(required = false) LocalDate date,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(goalService.freezeDay(loggedInUser, date));
    }
}
