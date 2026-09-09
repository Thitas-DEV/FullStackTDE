package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.UserResponseDTO;
import com.unifan.FullStackTDE.dto.UserUpdateDTO;
import com.unifan.FullStackTDE.model.Role;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.ExamRepository;
import com.unifan.FullStackTDE.repository.QuestionRepository;
import com.unifan.FullStackTDE.repository.RoleRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public Page<UserResponseDTO> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toDTO);
    }

    public UserResponseDTO findById(Integer id) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        return toDTO(user);
    }

    public UserResponseDTO create(User user, Integer roleId) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already in use");
        }
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RuntimeException("Role not found"));
        user.setRole(UserRole.valueOf(role.getName()));
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return toDTO(userRepository.save(user));
    }

    public UserResponseDTO update(Integer id, UserUpdateDTO dto, User loggedInUser) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin && !user.getId().equals(loggedInUser.getId())) {
            throw new RuntimeException("You can only update your own profile");
        }

        if (dto.getName() != null) user.setName(dto.getName());
        
        if (dto.getEmail() != null && !dto.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(dto.getEmail())) {
                throw new RuntimeException("Email already in use");
            }
            user.setEmail(dto.getEmail());
        }

        if (dto.getPassword() != null) {
            if (!isAdmin) {
                if (dto.getOldPassword() == null || !passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
                    throw new RuntimeException("Old password is required and must match");
                }
            }
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (isAdmin && dto.getRoleId() != null) {
            Role role = roleRepository.findById(dto.getRoleId()).orElseThrow(() -> new RuntimeException("Role not found"));
            user.setRole(UserRole.valueOf(role.getName()));
        }

        return toDTO(userRepository.save(user));
    }

    public void delete(Integer id) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        
        // Regra do TDE: Apenas um usuário admin pode remover outro usuário, 
        // desde que o usuário removido não possua questões e avaliações criadas por ele;
        boolean hasQuestions = questionRepository.existsByAuthorId(id);
        boolean hasExams = examRepository.existsByAuthorId(id);
        
        if (hasQuestions || hasExams) {
            throw new RuntimeException("Cannot delete user with associated questions or exams");
        }
        
        userRepository.delete(user);
    }

    private UserResponseDTO toDTO(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .roleName(user.getRole() != null ? user.getRole().name() : null)
                .build();
    }
}
