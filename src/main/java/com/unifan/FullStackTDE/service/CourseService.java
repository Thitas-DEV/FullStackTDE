package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.CourseDTO;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.repository.CourseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class CourseService {

    @Autowired
    private CourseRepository courseRepository;

    public Page<CourseDTO> findAll(Pageable pageable) {
        return courseRepository.findAll(pageable).map(this::toDTO);
    }

    public CourseDTO findById(Integer id) {
        Course course = courseRepository.findById(id).orElseThrow(() -> new RuntimeException("Course not found"));
        return toDTO(course);
    }

    public CourseDTO create(CourseDTO dto) {
        Course course = new Course();
        course.setName(dto.getName());
        course.setDescription(dto.getDescription());
        course.setClassFormat(dto.getClassFormat());
        return toDTO(courseRepository.save(course));
    }

    public CourseDTO update(Integer id, CourseDTO dto) {
        Course course = courseRepository.findById(id).orElseThrow(() -> new RuntimeException("Course not found"));
        if (dto.getName() != null) course.setName(dto.getName());
        if (dto.getDescription() != null) course.setDescription(dto.getDescription());
        if (dto.getClassFormat() != null) course.setClassFormat(dto.getClassFormat());
        return toDTO(courseRepository.save(course));
    }

    public void delete(Integer id) {
        Course course = courseRepository.findById(id).orElseThrow(() -> new RuntimeException("Course not found"));
        // O TDE exige: Um curso só poderá ser removido caso não existam disciplinas, avaliações e/ou usuários associados a ele
        // Trataremos via exception no DB de restrição FK ou podemos consultar (para fins de agilidade, confiaremos na constraint do BD)
        try {
            courseRepository.delete(course);
        } catch (Exception e) {
            throw new RuntimeException("Cannot delete course. It has associated subjects, exams or users.", e);
        }
    }

    private CourseDTO toDTO(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setName(course.getName());
        dto.setDescription(course.getDescription());
        dto.setClassFormat(course.getClassFormat());
        return dto;
    }
}
