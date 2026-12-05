package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.TopicDTO;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.model.MainTopic;
import com.unifan.FullStackTDE.repository.MainTopicRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/topics")
public class TopicController {

    private final MainTopicRepository mainTopicRepository;

    public TopicController(MainTopicRepository mainTopicRepository) {
        this.mainTopicRepository = mainTopicRepository;
    }

    @GetMapping
    public ResponseEntity<List<TopicDTO>> listTopics() {
        List<TopicDTO> topics = mainTopicRepository.findAll().stream()
                .map(t -> TopicDTO.builder().id(t.getId()).name(t.getName()).build())
                .toList();
        return ResponseEntity.ok(topics);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR', 'ADMIN')")
    public ResponseEntity<TopicDTO> createTopic(@RequestBody @Valid TopicDTO data) {
        String normalized = data.getName().trim();
        if (mainTopicRepository.findByNameIgnoreCase(normalized).isPresent()) {
            throw new ConflictException("Tópico principal já cadastrado");
        }
        MainTopic saved = mainTopicRepository.save(MainTopic.builder().name(normalized).build());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TopicDTO.builder().id(saved.getId()).name(saved.getName()).build());
    }
}
