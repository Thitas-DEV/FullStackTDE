package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.AcceptInviteDTO;
import com.unifan.FullStackTDE.dto.CreateInviteDTO;
import com.unifan.FullStackTDE.dto.InviteResponseDTO;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.model.FacultyInvite;
import com.unifan.FullStackTDE.model.Subject;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.CourseRepository;
import com.unifan.FullStackTDE.repository.CourseSubjectRepository;
import com.unifan.FullStackTDE.repository.FacultyInviteRepository;
import com.unifan.FullStackTDE.repository.SubjectRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class FacultyInviteService {

    private final FacultyInviteRepository inviteRepository;
    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final CourseSubjectRepository courseSubjectRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public FacultyInviteService(
            FacultyInviteRepository inviteRepository,
            CourseRepository courseRepository,
            SubjectRepository subjectRepository,
            CourseSubjectRepository courseSubjectRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.inviteRepository = inviteRepository;
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.courseSubjectRepository = courseSubjectRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<InviteResponseDTO> listActiveInvites(Integer courseId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        return inviteRepository
                .findAllByCourseIdAndUsedFalseAndExpiresAtAfterOrderByCreatedAtDesc(courseId, Instant.now())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public InviteResponseDTO createInvite(Integer courseId, CreateInviteDTO dto, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso não encontrado"));

        Subject subject = null;
        if (dto != null && dto.getSubjectId() != null) {
            if (!courseSubjectRepository.existsByCourseIdAndSubjectId(courseId, dto.getSubjectId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "A disciplina selecionada não pertence a este curso");
            }
            subject = subjectRepository.findById(dto.getSubjectId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disciplina não encontrada"));
        }

        int days = (dto != null && dto.getExpirationDays() != null) ? dto.getExpirationDays() : 7;
        Instant now = Instant.now();

        FacultyInvite invite = FacultyInvite.builder()
                .token(generateToken())
                .course(course)
                .subject(subject)
                .createdBy(coordinator)
                .createdAt(now)
                .expiresAt(now.plus(Duration.ofDays(days)))
                .used(false)
                .build();

        return toDTO(inviteRepository.save(invite));
    }

    @Transactional
    public void revokeInvite(Integer courseId, Long inviteId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        FacultyInvite invite = inviteRepository.findByIdAndCourseId(inviteId, courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Convite não encontrado"));

        inviteRepository.delete(invite);
    }

    @Transactional(readOnly = true)
    public InviteResponseDTO getValidPublicInvite(String token) {
        FacultyInvite invite = loadAndValidateInvite(token);
        return toDTO(invite);
    }

    @Transactional
    public void acceptInvite(String token, AcceptInviteDTO dto) {
        FacultyInvite invite = loadAndValidateInvite(token);

        String normalizedEmail = dto.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Este e-mail já está cadastrado no sistema.");
        }

        List<Course> courses = new ArrayList<>();
        courses.add(invite.getCourse());

        List<Subject> subjects = new ArrayList<>();
        if (invite.getSubject() != null) {
            subjects.add(invite.getSubject());
        }

        User professor = User.builder()
                .name(dto.getName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(UserRole.PROFESSOR)
                .courses(courses)
                .subjects(subjects)
                .build();

        userRepository.save(professor);

        // Uso único: marca como consumido para sair imediatamente da lista ativa do coordenador
        invite.setUsed(true);
        invite.setUsedAt(Instant.now());
        inviteRepository.save(invite);
    }

    private FacultyInvite loadAndValidateInvite(String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Link de convite inválido.");
        }

        FacultyInvite invite = inviteRepository.findByToken(token.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Convite não encontrado."));

        if (invite.isUsed()) {
            throw new ResponseStatusException(
                    HttpStatus.GONE, "Este link de convite já foi utilizado.");
        }

        if (!invite.getExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.GONE, "Este link de convite expirou.");
        }

        return invite;
    }

    private void assertCoordinatorAccess(Integer courseId, User coordinator) {
        if (!userRepository.existsByIdAndCoursesId(coordinator.getId(), courseId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não está alocado neste curso");
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        return "inv_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private InviteResponseDTO toDTO(FacultyInvite invite) {
        return InviteResponseDTO.builder()
                .id(invite.getId())
                .token(invite.getToken())
                .courseId(invite.getCourse().getId())
                .courseName(invite.getCourse().getName())
                .subjectId(invite.getSubject() != null ? invite.getSubject().getId() : null)
                .subjectName(invite.getSubject() != null ? invite.getSubject().getName() : null)
                .roleName(UserRole.PROFESSOR.name())
                .singleUse(true)
                .createdAt(invite.getCreatedAt())
                .expiresAt(invite.getExpiresAt())
                .build();
    }
}
