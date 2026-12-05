package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.UserProfileDTO;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.model.enums.Shift;
import com.unifan.FullStackTDE.dto.UserResponseDTO;
import com.unifan.FullStackTDE.dto.UserUpdateDTO;
import com.unifan.FullStackTDE.exception.BusinessException;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.exception.ForbiddenException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.model.Role;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private FacultyInviteRepository facultyInviteRepository;

    @Autowired
    private UserGoalRepository userGoalRepository;

    @Autowired
    private UserContributionLogRepository contributionLogRepository;

    @Autowired
    private UserStreakRepository userStreakRepository;

    @Autowired
    private UserStreakFreezeRepository userStreakFreezeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CourseSubjectRepository courseSubjectRepository;

    @Transactional(readOnly = true)
    public Page<UserResponseDTO> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO findById(Integer id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        return toDTO(user);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getProfileByEmail(String email) {
        User user = (User) userRepository.findByEmail(email);
        if (user == null) {
            throw new ResourceNotFoundException("Usuário não encontrado");
        }
        return toDTO(user);
    }

    @Transactional(readOnly = true)
    public UserProfileDTO getDetailedProfile(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        Integer roleId = user.getRole() != null
                ? roleRepository.findByName(user.getRole().name()).map(Role::getId).orElse(null)
                : null;

        String courseRoleLabel = user.getRole() == UserRole.COORDENADOR ? "Coordenador" : "Professor";

        List<UserProfileDTO.AllocatedCourseDTO> allocatedCourses = user.getCourses() == null
                ? Collections.emptyList()
                : user.getCourses().stream().map(course -> {
                    List<String> shifts = courseSubjectRepository
                            .findAllByCourseIdOrderBySubjectNameAsc(course.getId())
                            .stream()
                            .map(cs -> cs.getSubject().getShift())
                            .distinct()
                            .map(shift -> shift == Shift.VESPERTINO ? "Vespertino" : "Noturno")
                            .toList();

                    return UserProfileDTO.AllocatedCourseDTO.builder()
                            .id(course.getId())
                            .code(String.format("CRS-%03d", course.getId()))
                            .name(course.getName())
                            .shifts(shifts)
                            .role(courseRoleLabel)
                            .build();
                }).toList();

        return UserProfileDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .roleId(roleId)
                .profilePicture(user.getProfilePicture())
                .roleName(user.getRole() != null ? user.getRole().name() : null)
                .createdAt(user.getCreatedAt())
                .allocatedCourses(allocatedCourses)
                .authoredQuestionsCount(questionRepository.countByAuthorId(userId))
                .approvedQuestionsCount(
                        questionRepository.countByAuthorIdAndQuestionStatus(userId, QuestionStatus.APPROVED))
                .pendingQuestionsCount(
                        questionRepository.countByAuthorIdAndQuestionStatus(userId, QuestionStatus.AWAIT_REVISION))
                .build();
    }

    @Transactional
    public UserResponseDTO create(User user, Integer roleId) {
        String normalizedEmail = user.getEmail() != null ? user.getEmail().trim().toLowerCase() : "";
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("E-mail já está em uso");
        }
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Cargo (role) não encontrado"));
        user.setEmail(normalizedEmail);
        user.setRole(UserRole.valueOf(role.getName()));
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return toDTO(userRepository.save(user));
    }

    @Transactional
    public UserResponseDTO update(Integer id, UserUpdateDTO dto, User loggedInUser) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        boolean isAdmin = loggedInUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !user.getId().equals(loggedInUser.getId())) {
            throw new ForbiddenException("Você só pode atualizar o seu próprio perfil");
        }

        if (dto.getName() != null) {
            String trimmedName = dto.getName().trim();
            if (trimmedName.isEmpty()) {
                throw new BusinessException("O nome não pode ficar em branco");
            }
            user.setName(trimmedName);
        }

        if (dto.getEmail() != null) {
            String normalizedEmail = dto.getEmail().trim().toLowerCase();
            if (normalizedEmail.isEmpty()) {
                throw new BusinessException("O e-mail não pode ficar em branco");
            }
            if (!normalizedEmail.equalsIgnoreCase(user.getEmail())) {
                if (userRepository.existsByEmail(normalizedEmail)) {
                    throw new ConflictException("E-mail já está em uso");
                }
                user.setEmail(normalizedEmail);
            }
        }

        if (dto.getPassword() != null) {
            if (dto.getPassword().isBlank()) {
                throw new BusinessException("A nova senha não pode ficar em branco");
            }
            if (!isAdmin) {
                if (dto.getOldPassword() == null
                        || !passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
                    throw new BusinessException("A senha atual é obrigatória e deve conferir");
                }
            }
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (isAdmin && dto.getRoleId() != null) {
            Role role = roleRepository.findById(dto.getRoleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cargo (role) não encontrado"));
            user.setRole(UserRole.valueOf(role.getName()));
        }

        if (isAdmin && dto.getCourseIds() != null) {
            List<Course> allocatedCourses = new ArrayList<>(courseRepository.findAllById(dto.getCourseIds()));
            user.setCourses(allocatedCourses);
        }

        return toDTO(userRepository.save(user));
    }

    @Transactional
    public void delete(Integer id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        // Regra do TDE: Apenas um usuário admin pode remover outro usuário,
        // desde que o usuário removido não possua questões, avaliações ou convites
        // criados por ele
        boolean hasQuestions = questionRepository.existsByAuthorId(id);
        boolean hasExams = examRepository.existsByAuthorId(id);
        boolean hasInvites = facultyInviteRepository.existsByCreatedById(id);

        if (hasQuestions || hasExams || hasInvites) {
            throw new ConflictException(
                    "Não é possível excluir o usuário porque ele possui questões, avaliações ou convites vinculados");
        }

        refreshTokenRepository.deleteByUserId(id);
        contributionLogRepository.deleteByUserId(id);
        userGoalRepository.deleteByUserId(id);
        userStreakFreezeRepository.deleteByUserId(id);
        userStreakRepository.deleteByUserId(id);
        userRepository.delete(user);
    }

    public UserResponseDTO toDTO(User user) {
        Integer roleId = null;
        if (user.getRole() != null) {
            roleId = roleRepository.findByName(user.getRole().name())
                    .map(Role::getId)
                    .orElse(null);
        }
        List<Integer> courseIds = user.getCourses() != null
                ? user.getCourses().stream().map(Course::getId).toList()
                : Collections.emptyList();

        return UserResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .roleId(roleId)
                .roleName(user.getRole() != null ? user.getRole().name() : null)
                .courseIds(courseIds)
                .profilePicture(user.getProfilePicture())
                .build();
    }

    @Transactional
    public UserResponseDTO updateAvatar(Integer userId, String profilePicture) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        user.setProfilePicture(profilePicture);
        return toDTO(userRepository.save(user));
    }

}
