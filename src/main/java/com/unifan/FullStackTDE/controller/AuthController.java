package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.AuthDTO;
import com.unifan.FullStackTDE.dto.RegisterDTO;
import com.unifan.FullStackTDE.model.Role;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.RoleRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import com.unifan.FullStackTDE.security.TokenService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    private PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    public ResponseEntity login(@RequestBody @Valid AuthDTO data) {
        var usernamePassword = new UsernamePasswordAuthenticationToken(data.getEmail(), data.getPassword());
        var auth = this.authenticationManager.authenticate(usernamePassword);

        var token = tokenService.generateToken((User) auth.getPrincipal());
        return ResponseEntity.ok(Map.of("token", token));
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

        userRepository.save(user);

        return ResponseEntity.ok().build();
    }
}
