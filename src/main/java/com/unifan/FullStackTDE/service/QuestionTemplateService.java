package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.QuestionTemplateDTO;
import com.unifan.FullStackTDE.model.QuestionTemplate;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.repository.QuestionTemplateRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class QuestionTemplateService {

    private final QuestionTemplateRepository repository;

    public QuestionTemplateService(QuestionTemplateRepository repository) {
        this.repository = repository;
    }

    public List<QuestionTemplateDTO> listMine(User user) {
        return repository.findAllByAuthorIdOrderByUpdatedAtDesc(user.getId()).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public QuestionTemplateDTO create(QuestionTemplateDTO payload, User user) {
        String name = payload.getName() != null ? payload.getName().trim() : "";
        String body = payload.getBody() != null ? payload.getBody() : "";
        if (name.isEmpty() || body.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome e corpo do modelo são obrigatórios.");
        }

        QuestionTemplate template = QuestionTemplate.builder()
                .name(name)
                .category(payload.getCategory() != null && !payload.getCategory().isBlank()
                        ? payload.getCategory().trim()
                        : "Personalizado")
                .description(payload.getDescription() != null ? payload.getDescription().trim() : null)
                .body(body)
                .isDefault(false)
                .author(user)
                .build();

        return toDTO(repository.save(template));
    }

    @Transactional
    public void delete(Integer id, User user) {
        QuestionTemplate template = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modelo não encontrado."));

        if (template.isDefault() || template.getAuthor() == null || !template.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissão para excluir este modelo.");
        }

        repository.delete(template);
    }

    private QuestionTemplateDTO toDTO(QuestionTemplate t) {
        return QuestionTemplateDTO.builder()
                .id(t.getId())
                .name(t.getName())
                .category(t.getCategory())
                .description(t.getDescription())
                .body(t.getBody())
                .isDefault(t.isDefault())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
