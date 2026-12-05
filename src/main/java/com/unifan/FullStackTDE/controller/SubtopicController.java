package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.SubtopicDTO;
import com.unifan.FullStackTDE.model.Subtopic;
import com.unifan.FullStackTDE.repository.SubtopicRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/subtopics")
@PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
public class SubtopicController {

    private final SubtopicRepository subtopicRepository;

    public SubtopicController(SubtopicRepository subtopicRepository) {
        this.subtopicRepository = subtopicRepository;
    }

    @GetMapping
    public ResponseEntity<List<SubtopicDTO>> listAll() {
        List<SubtopicDTO> list = subtopicRepository.findAllByOrderByNameAsc().stream()
                .map(s -> SubtopicDTO.builder().id(s.getId()).name(s.getName()).build())
                .toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping
    public ResponseEntity<SubtopicDTO> create(@RequestBody @Valid SubtopicDTO payload) {
        String normalized = payload.getName() != null ? payload.getName().trim() : "";
        if (normalized.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome do subtópico é obrigatório.");
        }

        Subtopic subtopic = subtopicRepository.findByNameIgnoreCase(normalized)
                .orElseGet(() -> subtopicRepository.save(Subtopic.builder().name(normalized).build()));

        return ResponseEntity.ok(SubtopicDTO.builder()
                .id(subtopic.getId())
                .name(subtopic.getName())
                .build());
    }
}
