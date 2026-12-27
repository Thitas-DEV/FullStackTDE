package com.unifan.FullStackTDE.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.ZonedDateTime;

@Entity
@Table(name = "exam_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, length = 60)
    @Builder.Default
    private String category = "INSTITUCIONAL";

    @Column(name = "paper_size", nullable = false, length = 20)
    @Builder.Default
    private String paperSize = "A4";

    @Column(name = "columns_count", nullable = false)
    @Builder.Default
    private Integer columnsCount = 1;

    @Column(name = "font_size_pt", nullable = false)
    @Builder.Default
    private Integer fontSizePt = 11;

    @Column(name = "institution_name", nullable = false, length = 180)
    @Builder.Default
    private String institutionName = "Centro Universitário Nobre — UNIFAN";

    @Column(name = "header_instructions", columnDefinition = "text")
    private String headerInstructions;

    @Column(name = "latex_source", nullable = false, columnDefinition = "text")
    private String latexSource;

    @Column(name = "layout_config", columnDefinition = "text")
    private String layoutConfig;

    @Column(name = "enabled_question_presets", columnDefinition = "text")
    private String enabledQuestionPresets;

    @Column(name = "include_answer_sheet", nullable = false)
    @Builder.Default
    private boolean includeAnswerSheet = true;

    @Column(name = "include_grading_rubric", nullable = false)
    @Builder.Default
    private boolean includeGradingRubric = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "university_default", nullable = false)
    @Builder.Default
    private boolean universityDefault = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at")
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private ZonedDateTime updatedAt;
}
