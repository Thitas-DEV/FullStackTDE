package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.SubjectDTO;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.Subject;
import com.unifan.FullStackTDE.repository.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubjectService {

    @Autowired
    private SubjectRepository subjectRepository;

    public Page<SubjectDTO> findAll(Pageable pageable) {
        return subjectRepository.findAll(pageable).map(this::toDTO);
    }

    public SubjectDTO findById(Integer id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
        return toDTO(subject);
    }

    @Transactional
    public SubjectDTO create(SubjectDTO dto) {
        Subject subject = new Subject();
        subject.setName(dto.getName().trim());
        subject.setWorkload(dto.getWorkload());
        subject.setDescription(dto.getDescription());
        subject.setShift(dto.getShift());
        return toDTO(subjectRepository.save(subject));
    }

    @Transactional
    public SubjectDTO update(Integer id, SubjectDTO dto) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
        if (dto.getName() != null) {
            subject.setName(dto.getName().trim());
        }
        if (dto.getWorkload() != null) {
            subject.setWorkload(dto.getWorkload());
        }
        if (dto.getDescription() != null) {
            subject.setDescription(dto.getDescription());
        }
        if (dto.getShift() != null) {
            subject.setShift(dto.getShift());
        }
        return toDTO(subjectRepository.save(subject));
    }

    @Transactional
    public void delete(Integer id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
        // O TDE exige: Uma disciplina só poderá ser removida caso não existam questões, avaliações ou usuários associados a ela
        try {
            subjectRepository.delete(subject);
            subjectRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException(
                    "Não é possível excluir a disciplina porque existem questões, avaliações, cursos ou usuários vinculados.");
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
