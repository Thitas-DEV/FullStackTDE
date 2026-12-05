package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.AcceptInviteDTO;
import com.unifan.FullStackTDE.dto.InviteResponseDTO;
import com.unifan.FullStackTDE.service.FacultyInviteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/invites")
public class InviteController {

    private final FacultyInviteService facultyInviteService;

    public InviteController(FacultyInviteService facultyInviteService) {
        this.facultyInviteService = facultyInviteService;
    }

    @GetMapping("/{token}")
    public ResponseEntity<InviteResponseDTO> getInvite(@PathVariable String token) {
        return ResponseEntity.ok(facultyInviteService.getValidPublicInvite(token));
    }

    @PostMapping("/{token}/accept")
    public ResponseEntity<Map<String, String>> acceptInvite(
            @PathVariable String token,
            @RequestBody @Valid AcceptInviteDTO data) {
        facultyInviteService.acceptInvite(token, data);
        return ResponseEntity.ok(Map.of("message", "Cadastro realizado com sucesso"));
    }
}
