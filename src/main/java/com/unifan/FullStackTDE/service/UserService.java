package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.UserProfileDTO;
import com.unifan.FullStackTDE.model.enums.QuestionStatus;
import com.unifan.FullStackTDE.model.enums.Shift;
import com.unifan.FullStackTDE.repository.CourseSubjectRepository;

import com.unifan.FullStackTDE.dto.UserResponseDTO;
import com.unifan.FullStackTDE.dto.UserUpdateDTO;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.model.Role;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.CourseRepository;
import com.unifan.FullStackTDE.repository.ExamRepository;
import com.unifan.FullStackTDE.repository.QuestionRepository;
import com.unifan.FullStackTDE.repository.RoleRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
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
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CourseSubjectRepository courseSubjectRepository;

    @Transactional(readOnly = true)
    public Page<UserResponseDTO> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO findById(Integer id) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        return toDTO(user);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getProfileByEmail(String email) {
        User user = (User) userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        return toDTO(user);
    }

    @Transactional(readOnly = true)
    public UserProfileDTO getDetailedProfile(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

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

    public UserResponseDTO create(User user, Integer roleId) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already in use");
        }
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RuntimeException("Role not found"));
        user.setRole(UserRole.valueOf(role.getName()));
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return toDTO(userRepository.save(user));
    }

    @Transactional
    public UserResponseDTO update(Integer id, UserUpdateDTO dto, User loggedInUser) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        boolean isAdmin = loggedInUser.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !user.getId().equals(loggedInUser.getId())) {
            throw new RuntimeException("You can only update your own profile");
        }

        if (dto.getName() != null)
            user.setName(dto.getName());

        if (dto.getEmail() != null && !dto.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(dto.getEmail())) {
                throw new RuntimeException("Email already in use");
            }
            user.setEmail(dto.getEmail());
        }

        if (dto.getPassword() != null) {
            if (!isAdmin) {
                if (dto.getOldPassword() == null
                        || !passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
                    throw new RuntimeException("Old password is required and must match");
                }
            }
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (isAdmin && dto.getRoleId() != null) {
            Role role = roleRepository.findById(dto.getRoleId())
                    .orElseThrow(() -> new RuntimeException("Role not found"));
            user.setRole(UserRole.valueOf(role.getName()));
        }

        if (isAdmin && dto.getCourseIds() != null) {
            List<Course> allocatedCourses = new ArrayList<>(courseRepository.findAllById(dto.getCourseIds()));
            user.setCourses(allocatedCourses);
        }

        return toDTO(userRepository.save(user));
    }

    public void delete(Integer id) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        // Regra do TDE: Apenas um usuário admin pode remover outro usuário,
        // desde que o usuário removido não possua questões e avaliações criadas por
        // ele;
        boolean hasQuestions = questionRepository.existsByAuthorId(id);
        boolean hasExams = examRepository.existsByAuthorId(id);

        if (hasQuestions || hasExams) {
            throw new RuntimeException("Cannot delete user with associated questions or exams");
        }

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
                .build();
    }
}
