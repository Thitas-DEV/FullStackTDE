package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.UserProfileDTO;
import com.unifan.FullStackTDE.dto.ApiMessageResponse;
import com.unifan.FullStackTDE.dto.UserResponseDTO;
import com.unifan.FullStackTDE.dto.UserUpdateDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<UserResponseDTO>> listAll(Pageable pageable) {
        return ResponseEntity.ok(userService.findAll(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponseDTO> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.findById(id));
    }

    @PutMapping("/me/avatar")
    public ResponseEntity<UserResponseDTO> updateMyAvatar(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(userService.updateAvatar(loggedInUser.getId(), body.get("profilePicture")));
    }

    @DeleteMapping("/me/avatar")
    public ResponseEntity<UserResponseDTO> removeMyAvatar(@AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(userService.updateAvatar(loggedInUser.getId(), null));
    }

    @GetMapping("/me/profile")
    public ResponseEntity<UserProfileDTO> getMyProfile(@AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(userService.getDetailedProfile(loggedInUser.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDTO> update(
            @PathVariable Integer id,
            @RequestBody @Valid UserUpdateDTO data,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(userService.update(id, data, loggedInUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiMessageResponse> delete(@PathVariable Integer id) {
        userService.delete(id);

        return ResponseEntity.ok(ApiMessageResponse.of("Usuário removido com sucesso", id));

    }

}
