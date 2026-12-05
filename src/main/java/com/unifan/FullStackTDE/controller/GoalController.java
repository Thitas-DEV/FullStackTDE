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

import java.util.List;

@RestController
@RequestMapping("/goals")
@PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR', 'ADMIN')")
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
}
