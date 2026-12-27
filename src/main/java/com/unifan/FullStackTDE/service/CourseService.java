package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.CourseDTO;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.repository.CourseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseService {

    @Autowired
    private CourseRepository courseRepository;

    public Page<CourseDTO> findAll(Pageable pageable) {
        return courseRepository.findAll(pageable).map(this::toDTO);
    }

    public CourseDTO findById(Integer id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Curso não encontrado"));
        return toDTO(course);
    }

    @Transactional
    public CourseDTO create(CourseDTO dto) {
        Course course = new Course();
        course.setName(dto.getName().trim());
        course.setDescription(dto.getDescription());
        course.setClassFormat(dto.getClassFormat());
        return toDTO(courseRepository.save(course));
    }

    @Transactional
    public CourseDTO update(Integer id, CourseDTO dto) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Curso não encontrado"));
        if (dto.getName() != null) {
            course.setName(dto.getName().trim());
        }
        if (dto.getDescription() != null) {
            course.setDescription(dto.getDescription());
        }
        if (dto.getClassFormat() != null) {
            course.setClassFormat(dto.getClassFormat());
        }
        return toDTO(courseRepository.save(course));
    }

    @Transactional
    public void delete(Integer id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Curso não encontrado"));
        // O TDE exige: Um curso só poderá ser removido caso não existam disciplinas, avaliações e/ou usuários associados a ele
        try {
            courseRepository.delete(course);
            courseRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException(
                    "Não é possível excluir o curso porque existem disciplinas, avaliações, convites ou usuários vinculados.");
        }
    }

    private CourseDTO toDTO(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setName(course.getName());
        dto.setDescription(course.getDescription());
        dto.setClassFormat(course.getClassFormat());
        if (course.getExamTemplate() != null) {
            dto.setExamTemplateId(course.getExamTemplate().getId());
            dto.setExamTemplateName(course.getExamTemplate().getName());
            dto.setExamTemplateCode(course.getExamTemplate().getCode());
        }
        return dto;
    }
}
