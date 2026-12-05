package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.TopicDTO;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.model.MainTopic;
import com.unifan.FullStackTDE.model.Subtopic;
import com.unifan.FullStackTDE.repository.MainTopicRepository;
import com.unifan.FullStackTDE.repository.SubtopicRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class TopicController {

    private final MainTopicRepository mainTopicRepository;
    private final SubtopicRepository subtopicRepository;

    public TopicController(MainTopicRepository mainTopicRepository, SubtopicRepository subtopicRepository) {
        this.mainTopicRepository = mainTopicRepository;
        this.subtopicRepository = subtopicRepository;
    }

    @GetMapping("/topics")
    public ResponseEntity<List<TopicDTO>> listTopics() {
        List<TopicDTO> topics = mainTopicRepository.findAll().stream()
                .map(t -> TopicDTO.builder().id(t.getId()).name(t.getName()).build())
                .toList();
        return ResponseEntity.ok(topics);
    }

    @PostMapping("/topics")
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

    @GetMapping("/subtopics")
    public ResponseEntity<List<TopicDTO>> listSubtopics() {
        List<TopicDTO> subtopics = subtopicRepository.findAll().stream()
                .map(s -> TopicDTO.builder().id(s.getId()).name(s.getName()).build())
                .toList();
        return ResponseEntity.ok(subtopics);
    }

    @PostMapping("/subtopics")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR', 'ADMIN')")
    public ResponseEntity<TopicDTO> createSubtopic(@RequestBody @Valid TopicDTO data) {
        String normalized = data.getName().trim();
        if (subtopicRepository.findByNameIgnoreCase(normalized).isPresent()) {
            throw new ConflictException("Subtópico já cadastrado");
        }
        Subtopic saved = subtopicRepository.save(Subtopic.builder().name(normalized).build());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TopicDTO.builder().id(saved.getId()).name(saved.getName()).build());
    }
}
