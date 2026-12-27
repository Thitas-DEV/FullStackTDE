package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.ExamTemplateCompileRequestDTO;
import com.unifan.FullStackTDE.dto.ExamTemplateDTO;
import com.unifan.FullStackTDE.exception.ConflictException;
import com.unifan.FullStackTDE.exception.ResourceNotFoundException;
import com.unifan.FullStackTDE.model.Course;
import com.unifan.FullStackTDE.model.ExamTemplate;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.repository.CourseRepository;
import com.unifan.FullStackTDE.repository.ExamTemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class ExamTemplateService {

    private final ExamTemplateRepository examTemplateRepository;
    private final CourseRepository courseRepository;
    private final LatexPdfCompilerService compilerService;

    public ExamTemplateService(
            ExamTemplateRepository examTemplateRepository,
            CourseRepository courseRepository,
            LatexPdfCompilerService compilerService) {
        this.examTemplateRepository = examTemplateRepository;
        this.courseRepository = courseRepository;
        this.compilerService = compilerService;
    }

    @Transactional(readOnly = true)
    public List<ExamTemplateDTO> listAll(boolean activeOnly) {
        List<ExamTemplate> entities = activeOnly
                ? examTemplateRepository.findAllByActiveTrueOrderByUniversityDefaultDescNameAsc()
                : examTemplateRepository.findAllByOrderByUniversityDefaultDescNameAsc();
        return entities.stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ExamTemplateDTO findById(Integer id) {
        return toDTO(getEntity(id));
    }

    @Transactional
    public ExamTemplateDTO create(ExamTemplateDTO dto, User author) {
        String normalizedCode = normalizeCode(dto.getCode());
        if (examTemplateRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("Já existe um modelo de prova com o código '" + normalizedCode + "'.");
        }

        boolean shouldBeDefault = dto.isUniversityDefault() || examTemplateRepository.count() == 0;
        if (shouldBeDefault) {
            clearUniversityDefault();
        }

        ExamTemplate entity = ExamTemplate.builder()
                .code(normalizedCode)
                .name(dto.getName().trim())
                .description(trimOrNull(dto.getDescription()))
                .category(notBlank(dto.getCategory(), "INSTITUCIONAL").toUpperCase(Locale.ROOT))
                .paperSize(notBlank(dto.getPaperSize(), "A4").toUpperCase(Locale.ROOT))
                .columnsCount(dto.getColumnsCount() != null && dto.getColumnsCount() == 2 ? 2 : 1)
                .fontSizePt(dto.getFontSizePt() != null ? dto.getFontSizePt() : 11)
                .institutionName(notBlank(dto.getInstitutionName(), "Centro Universitário Nobre — UNIFAN"))
                .headerInstructions(trimOrNull(dto.getHeaderInstructions()))
                .latexSource(dto.getLatexSource())
                .layoutConfig(trimOrNull(dto.getLayoutConfig()))
                .enabledQuestionPresets(joinPresets(dto.getEnabledQuestionPresets()))
                .includeAnswerSheet(dto.isIncludeAnswerSheet())
                .includeGradingRubric(dto.isIncludeGradingRubric())
                .active(shouldBeDefault || dto.isActive())
                .universityDefault(shouldBeDefault)
                .createdBy(author)
                .build();

        return toDTO(examTemplateRepository.save(entity));
    }

    @Transactional
    public ExamTemplateDTO update(Integer id, ExamTemplateDTO dto) {
        ExamTemplate entity = getEntity(id);
        String normalizedCode = normalizeCode(dto.getCode());
        if (examTemplateRepository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new ConflictException("Já existe outro modelo de prova com o código '" + normalizedCode + "'.");
        }

        if (dto.isUniversityDefault() && !entity.isUniversityDefault()) {
            clearUniversityDefault();
            entity.setUniversityDefault(true);
            entity.setActive(true);
        } else if (!dto.isUniversityDefault() && entity.isUniversityDefault()) {
            entity.setUniversityDefault(false);
        }

        entity.setCode(normalizedCode);
        entity.setName(dto.getName().trim());
        entity.setDescription(trimOrNull(dto.getDescription()));
        entity.setCategory(notBlank(dto.getCategory(), "INSTITUCIONAL").toUpperCase(Locale.ROOT));
        entity.setPaperSize(notBlank(dto.getPaperSize(), "A4").toUpperCase(Locale.ROOT));
        entity.setColumnsCount(dto.getColumnsCount() != null && dto.getColumnsCount() == 2 ? 2 : 1);
        entity.setFontSizePt(dto.getFontSizePt() != null ? dto.getFontSizePt() : 11);
        entity.setInstitutionName(notBlank(dto.getInstitutionName(), "Centro Universitário Nobre — UNIFAN"));
        entity.setHeaderInstructions(trimOrNull(dto.getHeaderInstructions()));
        entity.setLatexSource(dto.getLatexSource());
        entity.setLayoutConfig(trimOrNull(dto.getLayoutConfig()));
        entity.setEnabledQuestionPresets(joinPresets(dto.getEnabledQuestionPresets()));
        entity.setIncludeAnswerSheet(dto.isIncludeAnswerSheet());
        entity.setIncludeGradingRubric(dto.isIncludeGradingRubric());
        if (!entity.isUniversityDefault()) {
            entity.setActive(dto.isActive());
        }

        return toDTO(examTemplateRepository.save(entity));
    }

    @Transactional
    public ExamTemplateDTO setUniversityDefault(Integer id) {
        ExamTemplate entity = getEntity(id);
        clearUniversityDefault();
        entity.setUniversityDefault(true);
        entity.setActive(true);
        return toDTO(examTemplateRepository.save(entity));
    }

    @Transactional
    public void delete(Integer id) {
        ExamTemplate entity = getEntity(id);
        List<Course> linkedCourses = courseRepository.findAllByExamTemplateId(id);
        for (Course course : linkedCourses) {
            course.setExamTemplate(null);
            courseRepository.save(course);
        }
        boolean wasDefault = entity.isUniversityDefault();
        examTemplateRepository.delete(entity);
        examTemplateRepository.flush();

        if (wasDefault) {
            examTemplateRepository.findAllByActiveTrueOrderByUniversityDefaultDescNameAsc()
                    .stream()
                    .findFirst()
                    .ifPresent(replacement -> {
                        replacement.setUniversityDefault(true);
                        examTemplateRepository.save(replacement);
                    });
        }
    }

    @Transactional(readOnly = true)
    public LatexPdfCompilerService.CompiledPdfResult compileSavedTemplate(Integer id, String courseName) {
        ExamTemplate entity = getEntity(id);
        ExamTemplateCompileRequestDTO req = ExamTemplateCompileRequestDTO.builder()
                .name(entity.getName())
                .code(entity.getCode())
                .institutionName(entity.getInstitutionName())
                .courseName(courseName)
                .paperSize(entity.getPaperSize())
                .columnsCount(entity.getColumnsCount())
                .fontSizePt(entity.getFontSizePt())
                .headerInstructions(entity.getHeaderInstructions())
                .includeAnswerSheet(entity.isIncludeAnswerSheet())
                .includeGradingRubric(entity.isIncludeGradingRubric())
                .enabledQuestionPresets(splitPresets(entity.getEnabledQuestionPresets()))
                .latexSource(entity.getLatexSource())
                .layoutConfig(entity.getLayoutConfig())
                .build();
        return compilerService.compilePreview(req);
    }

    public LatexPdfCompilerService.CompiledPdfResult compileDraft(ExamTemplateCompileRequestDTO request) {
        return compilerService.compilePreview(request);
    }

    @Transactional(readOnly = true)
    public ExamTemplate getEntity(Integer id) {
        return examTemplateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Modelo de prova não encontrado."));
    }

    private void clearUniversityDefault() {
        examTemplateRepository.findByUniversityDefaultTrue().ifPresent(existing -> {
            existing.setUniversityDefault(false);
            examTemplateRepository.save(existing);
        });
    }

    public ExamTemplateDTO toDTO(ExamTemplate entity) {
        return ExamTemplateDTO.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .description(entity.getDescription())
                .category(entity.getCategory())
                .paperSize(entity.getPaperSize())
                .columnsCount(entity.getColumnsCount())
                .fontSizePt(entity.getFontSizePt())
                .institutionName(entity.getInstitutionName())
                .headerInstructions(entity.getHeaderInstructions())
                .latexSource(entity.getLatexSource())
                .layoutConfig(entity.getLayoutConfig())
                .enabledQuestionPresets(splitPresets(entity.getEnabledQuestionPresets()))
                .includeAnswerSheet(entity.isIncludeAnswerSheet())
                .includeGradingRubric(entity.isIncludeGradingRubric())
                .active(entity.isActive())
                .universityDefault(entity.isUniversityDefault())
                .createdByName(entity.getCreatedBy() != null ? entity.getCreatedBy().getName() : "Sistema")
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_-]", "-");
    }

    private static String notBlank(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    private static String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String joinPresets(List<String> presets) {
        if (presets == null || presets.isEmpty()) {
            return "";
        }
        return presets.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .distinct()
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }

    private static List<String> splitPresets(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
