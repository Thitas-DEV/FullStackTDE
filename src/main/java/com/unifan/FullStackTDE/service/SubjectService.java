package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.SubjectDTO;
import com.unifan.FullStackTDE.model.Subject;
import com.unifan.FullStackTDE.repository.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class SubjectService {

    @Autowired
    private SubjectRepository subjectRepository;

    public Page<SubjectDTO> findAll(Pageable pageable) {
        return subjectRepository.findAll(pageable).map(this::toDTO);
    }

    public SubjectDTO findById(Integer id) {
        Subject subject = subjectRepository.findById(id).orElseThrow(() -> new RuntimeException("Subject not found"));
        return toDTO(subject);
    }

    public SubjectDTO create(SubjectDTO dto) {
        Subject subject = new Subject();
        subject.setName(dto.getName());
        subject.setWorkload(dto.getWorkload());
        subject.setDescription(dto.getDescription());
        subject.setShift(dto.getShift());
        return toDTO(subjectRepository.save(subject));
    }

    public SubjectDTO update(Integer id, SubjectDTO dto) {
        Subject subject = subjectRepository.findById(id).orElseThrow(() -> new RuntimeException("Subject not found"));
        if (dto.getName() != null) subject.setName(dto.getName());
        if (dto.getWorkload() != null) subject.setWorkload(dto.getWorkload());
        if (dto.getDescription() != null) subject.setDescription(dto.getDescription());
        if (dto.getShift() != null) subject.setShift(dto.getShift());
        return toDTO(subjectRepository.save(subject));
    }

    public void delete(Integer id) {
        Subject subject = subjectRepository.findById(id).orElseThrow(() -> new RuntimeException("Subject not found"));
        // O TDE exige: Uma disciplina só poderá ser removida caso não existam questões, avaliações ou usuários associados a ela
        try {
            subjectRepository.delete(subject);
        } catch (Exception e) {
            throw new RuntimeException("Cannot delete subject. It has associated questions, exams or users.", e);
        }
    }

    private SubjectDTO toDTO(Subject subject) {
        SubjectDTO dto = new SubjectDTO();
        dto.setId(subject.getId());
        dto.setName(subject.getName());
        dto.setWorkload(subject.getWorkload());
        dto.setDescription(subject.getDescription());
        dto.setShift(subject.getShift());
        return dto;
    }
}
