package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.AuthDTO;
import com.unifan.FullStackTDE.dto.RegisterDTO;
import com.unifan.FullStackTDE.dto.UserResponseDTO;
import com.unifan.FullStackTDE.model.Role;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.RoleRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import com.unifan.FullStackTDE.security.TokenService;
import com.unifan.FullStackTDE.service.RefreshTokenService;
import com.unifan.FullStackTDE.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.repository.CourseRepository;
import java.util.List;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserResponseDTO> me(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.getProfileByEmail(user.getEmail()));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody @Valid AuthDTO data) {
        var usernamePassword = new UsernamePasswordAuthenticationToken(data.getEmail(), data.getPassword());
        var auth = this.authenticationManager.authenticate(usernamePassword);

        User user = (User) auth.getPrincipal();
        Integer roleId = resolveRoleId(user);
        String accessToken = tokenService.generateToken(user, roleId);

        ResponseCookie cookie;
        if (Boolean.TRUE.equals(data.getRememberMe())) {
            String rawRefreshToken = refreshTokenService.createRefreshToken(user);
            cookie = refreshTokenService.buildRefreshCookie(rawRefreshToken);
        } else {
            cookie = refreshTokenService.buildClearCookie();
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(Map.of("token", accessToken));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(name = RefreshTokenService.REFRESH_COOKIE_NAME, required = false) String refreshToken) {
        var rotatedOptional = refreshTokenService.validateAndRotate(refreshToken);

        if (rotatedOptional.isEmpty()) {
            ResponseCookie clearCookie = refreshTokenService.buildClearCookie();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                    .body(Map.of("error", "Refresh token inválido ou expirado"));
        }

        var rotated = rotatedOptional.get();
        Integer roleId = resolveRoleId(rotated.user());
        String newAccessToken = tokenService.generateToken(rotated.user(), roleId);
        ResponseCookie newRefreshCookie = refreshTokenService.buildRefreshCookie(rotated.rawRefreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, newRefreshCookie.toString())
                .body(Map.of("token", newAccessToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshTokenService.REFRESH_COOKIE_NAME, required = false) String refreshToken) {
        refreshTokenService.revoke(refreshToken);
        ResponseCookie clearCookie = refreshTokenService.buildClearCookie();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                .build();
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegisterDTO data) {
        if (userRepository.existsByEmail(data.getEmail())) {
            return ResponseEntity.badRequest().body("Email already in use");
        }

        if (data.getRoleId() == null || data.getRoleId() <= 0) {
            return ResponseEntity.badRequest().body("roleId não é valido");
        }

        var roleOptional = roleRepository.findById(data.getRoleId());
        if (roleOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("roleId não é valido");
        }

        Role role = roleOptional.get();
        UserRole userRole;
        try {
            userRole = UserRole.valueOf(role.getName());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("roleId não é valido");
        }

        User user = new User();
        user.setName(data.getName());
        user.setEmail(data.getEmail());
        user.setPassword(passwordEncoder.encode(data.getPassword()));
        user.setRole(userRole);

        if (data.getCourseId() != null) {
            Course course = courseRepository.findById(data.getCourseId()).orElse(null);
            if (course == null) {
                return ResponseEntity.badRequest().body("courseId não é valido");
            }
            user.setCourses(List.of(course));
        }

        userRepository.save(user);

        return ResponseEntity.ok().build();
    }

    private Integer resolveRoleId(User user) {
        if (user == null || user.getRole() == null) {
            return null;
        }
        return roleRepository.findByName(user.getRole().name())
                .map(Role::getId)
                .orElse(null);
    }
}
