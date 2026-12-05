package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.CoordinatorProfessorDTO;
import com.unifan.FullStackTDE.dto.CourseDTO;
import com.unifan.FullStackTDE.dto.SubjectDTO;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.model.CourseSubject;
import com.unifan.FullStackTDE.model.Subject;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.model.enums.UserRole;
import com.unifan.FullStackTDE.repository.CourseRepository;
import com.unifan.FullStackTDE.repository.CourseSubjectRepository;
import com.unifan.FullStackTDE.repository.SubjectRepository;
import com.unifan.FullStackTDE.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CoordinatorService {

    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final CourseSubjectRepository courseSubjectRepository;
    private final UserRepository userRepository;

    public CoordinatorService(
            CourseRepository courseRepository,
            SubjectRepository subjectRepository,
            CourseSubjectRepository courseSubjectRepository,
            UserRepository userRepository) {
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.courseSubjectRepository = courseSubjectRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseDTO> listAllocatedCourses(User coordinator) {
        return courseRepository.findAllByUserId(coordinator.getId())
                .stream()
                .map(this::toCourseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CoordinatorProfessorDTO> listAvailableProfessors() {
        return userRepository.findAllByRoleOrderByNameAsc(UserRole.PROFESSOR)
                .stream()
                .map(prof -> CoordinatorProfessorDTO.builder()
                        .id(prof.getId())
                        .name(prof.getName())
                        .email(prof.getEmail())
                        .subjectIds(List.of())
                        .subjectNames(List.of())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectDTO> listCourseSubjects(Integer courseId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        return courseSubjectRepository.findAllByCourseIdOrderBySubjectNameAsc(courseId)
                .stream()
                .map(cs -> toSubjectDTO(cs.getSubject()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CoordinatorProfessorDTO> listAllocatedProfessors(Integer courseId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        Set<Integer> courseSubjectIds = getCourseSubjectIds(courseId);
        return userRepository.findAllByCourseIdAndRoleWithSubjects(courseId, UserRole.PROFESSOR)
                .stream()
                .map(prof -> toProfessorDTO(prof, courseSubjectIds))
                .toList();
    }

    @Transactional
    public SubjectDTO addSubjectToCourse(Integer courseId, SubjectDTO dto, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso não encontrado"));

        String normalizedName = dto.getName().trim();
        Subject subject = subjectRepository.findByNameIgnoreCase(normalizedName)
                .orElseGet(() -> subjectRepository.save(
                        Subject.builder()
                                .name(normalizedName)
                                .workload(dto.getWorkload())
                                .description(dto.getDescription())
                                .shift(dto.getShift())
                                .build()
                ));

        if (!courseSubjectRepository.existsByCourseIdAndSubjectId(courseId, subject.getId())) {
            courseSubjectRepository.save(
                    CourseSubject.builder()
                            .course(course)
                            .subject(subject)
                            .build()
            );
        }

        return toSubjectDTO(subject);
    }

    @Transactional
    public void removeSubjectFromCourse(Integer courseId, Integer subjectId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        CourseSubject link = courseSubjectRepository.findByCourseIdAndSubjectId(courseId, subjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Disciplina não vinculada a este curso"));

        courseSubjectRepository.delete(link);

        List<User> courseProfessors = userRepository.findAllByCourseIdAndRoleWithSubjects(courseId, UserRole.PROFESSOR);
        for (User prof : courseProfessors) {
            if (prof.getSubjects() != null && prof.getSubjects().removeIf(s -> s.getId().equals(subjectId))) {
                userRepository.save(prof);
            }
        }
    }

    @Transactional
    public CoordinatorProfessorDTO allocateProfessorToSubject(
            Integer courseId,
            Integer professorId,
            Integer subjectId,
            User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso não encontrado"));

        if (!courseSubjectRepository.existsByCourseIdAndSubjectId(courseId, subjectId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Disciplina não pertence a este curso");
        }

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disciplina não encontrada"));

        User professor = userRepository.findById(professorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professor não encontrado"));

        if (professor.getRole() != UserRole.PROFESSOR) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O usuário informado não possui cargo PROFESSOR");
        }

        if (professor.getCourses() == null) {
            professor.setCourses(new ArrayList<>());
        }
        boolean alreadyInCourse = professor.getCourses().stream()
                .anyMatch(c -> c.getId().equals(courseId));
        if (!alreadyInCourse) {
            professor.getCourses().add(course);
        }

        if (professor.getSubjects() == null) {
            professor.setSubjects(new ArrayList<>());
        }
        boolean alreadyInSubject = professor.getSubjects().stream()
                .anyMatch(s -> s.getId().equals(subjectId));
        if (!alreadyInSubject) {
            professor.getSubjects().add(subject);
        }

        User saved = userRepository.save(professor);
        return toProfessorDTO(saved, getCourseSubjectIds(courseId));
    }

    @Transactional
    public void unallocateProfessorFromSubject(
            Integer courseId,
            Integer professorId,
            Integer subjectId,
            User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        User professor = userRepository.findById(professorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professor não encontrado"));

        if (professor.getSubjects() != null && professor.getSubjects().removeIf(s -> s.getId().equals(subjectId))) {
            userRepository.save(professor);
        }
    }

    @Transactional
    public void removeProfessorFromCourse(Integer courseId, Integer professorId, User coordinator) {
        assertCoordinatorAccess(courseId, coordinator);

        User professor = userRepository.findById(professorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Professor não encontrado"));

        Set<Integer> courseSubjectIds = getCourseSubjectIds(courseId);
        if (professor.getCourses() != null) {
            professor.getCourses().removeIf(c -> c.getId().equals(courseId));
        }
        if (professor.getSubjects() != null && !courseSubjectIds.isEmpty()) {
            professor.getSubjects().removeIf(s -> courseSubjectIds.contains(s.getId()));
        }
        userRepository.save(professor);
    }

    private void assertCoordinatorAccess(Integer courseId, User coordinator) {
        if (!userRepository.existsByIdAndCoursesId(coordinator.getId(), courseId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não está alocado neste curso");
        }
    }

    private Set<Integer> getCourseSubjectIds(Integer courseId) {
        return courseSubjectRepository.findAllByCourseIdOrderBySubjectNameAsc(courseId)
                .stream()
                .map(cs -> cs.getSubject().getId())
                .collect(Collectors.toSet());
    }

    private CourseDTO toCourseDTO(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setName(course.getName());
        dto.setDescription(course.getDescription());
        dto.setClassFormat(course.getClassFormat());
        return dto;
    }

    private SubjectDTO toSubjectDTO(Subject subject) {
        SubjectDTO dto = new SubjectDTO();
        dto.setId(subject.getId());
        dto.setName(subject.getName());
        dto.setWorkload(subject.getWorkload());
        dto.setDescription(subject.getDescription());
        dto.setShift(subject.getShift());
        return dto;
    }

    private CoordinatorProfessorDTO toProfessorDTO(User professor, Set<Integer> courseSubjectIds) {
        List<Subject> courseSubjects = professor.getSubjects() == null
                ? List.of()
                : professor.getSubjects().stream()
                .filter(s -> courseSubjectIds.contains(s.getId()))
                .toList();

        return CoordinatorProfessorDTO.builder()
                .id(professor.getId())
                .name(professor.getName())
                .email(professor.getEmail())
                .subjectIds(courseSubjects.stream().map(Subject::getId).toList())
                .subjectNames(courseSubjects.stream().map(Subject::getName).toList())
                .build();
    }
}
