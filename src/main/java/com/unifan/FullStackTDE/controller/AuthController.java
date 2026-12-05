package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.*;
import com.unifan.FullStackTDE.exception.BusinessException;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.model.Role;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.RoleRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import com.unifan.FullStackTDE.security.TokenService;
import com.unifan.FullStackTDE.service.RefreshTokenService;
import com.unifan.FullStackTDE.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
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
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.repository.CourseRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import java.time.Instant;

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
    public ResponseEntity<AuthTokenResponseDTO> login(@RequestBody @Valid AuthDTO data) {
        String normalizedEmail = data.getEmail().trim().toLowerCase();
        var usernamePassword = new UsernamePasswordAuthenticationToken(normalizedEmail, data.getPassword());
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

        AuthTokenResponseDTO body = AuthTokenResponseDTO.builder()
                .message("Autenticação realizada com sucesso")
                .token(accessToken)
                .tokenType("Bearer")
                .expiresIn(TokenService.EXPIRATION_SECONDS)
                .user(userService.getProfileByEmail(user.getEmail()))
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(body);
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(name = RefreshTokenService.REFRESH_COOKIE_NAME, required = false) String refreshToken,
            HttpServletRequest request) {
        var rotatedOptional = refreshTokenService.validateAndRotate(refreshToken);

        if (rotatedOptional.isEmpty()) {
            ResponseCookie clearCookie = refreshTokenService.buildClearCookie();
            ApiErrorResponse errorBody = ApiErrorResponse.builder()
                    .status(HttpStatus.UNAUTHORIZED.value())
                    .error("Refresh token inválido ou expirado")
                    .message("Refresh token inválido ou expirado")
                    .path(request.getRequestURI())
                    .timestamp(Instant.now())
                    .build();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                    .body(errorBody);
        }

        var rotated = rotatedOptional.get();
        Integer roleId = resolveRoleId(rotated.user());
        String newAccessToken = tokenService.generateToken(rotated.user(), roleId);
        ResponseCookie newRefreshCookie = refreshTokenService.buildRefreshCookie(rotated.rawRefreshToken());

        AuthTokenResponseDTO body = AuthTokenResponseDTO.builder()
                .message("Sessão renovada com sucesso")
                .token(newAccessToken)
                .tokenType("Bearer")
                .expiresIn(TokenService.EXPIRATION_SECONDS)
                .user(userService.getProfileByEmail(rotated.user().getEmail()))
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, newRefreshCookie.toString())
                .body(body);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiMessageResponse> logout(
            @CookieValue(name = RefreshTokenService.REFRESH_COOKIE_NAME, required = false) String refreshToken) {
        refreshTokenService.revoke(refreshToken);
        ResponseCookie clearCookie = refreshTokenService.buildClearCookie();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                .body(ApiMessageResponse.of("Logout realizado com sucesso"));
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponseDTO> register(@RequestBody @Valid RegisterDTO data) {
        String normalizedEmail = data.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("E-mail já está em uso");
        }

        if (data.getRoleId() == null || data.getRoleId() <= 0) {
            throw new BusinessException("roleId não é válido");
        }

        Role role = roleRepository.findById(data.getRoleId())
                .orElseThrow(() -> new BusinessException("roleId não é válido"));

        UserRole userRole;
        try {
            userRole = UserRole.valueOf(role.getName());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("roleId não é válido");
        }

        User user = new User();
        user.setName(data.getName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(data.getPassword()));
        user.setRole(userRole);

        if (data.getCourseId() != null) {
            Course course = courseRepository.findById(data.getCourseId())
                    .orElseThrow(() -> new BusinessException("courseId não é válido"));
            user.setCourses(List.of(course));
        }

        User saved = userRepository.save(user);

        RegisterResponseDTO response = RegisterResponseDTO.builder()
                .message("Usuário cadastrado com sucesso")
                .user(userService.toDTO(saved))
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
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
