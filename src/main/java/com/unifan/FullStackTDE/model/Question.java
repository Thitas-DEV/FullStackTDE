package com.unifan.FullStackTDE.model;

import com.unifan.FullStackTDE.model.enums.*;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.ZonedDateTime;
import java.util.Set;

@Entity
@Table(name = "questions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = true)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "main_topic_id", nullable = true)
    private MainTopic mainTopic;

    @Column(length = 255)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false)
    private QuestionType questionType;

    @Column(nullable = false, columnDefinition = "text")
    private String enunciation;

    @Enumerated(EnumType.STRING)
    @Column(name = "bloom_level")
    private BloomLevel bloomLevel;

    @Column(name = "expected_solution", columnDefinition = "text")
    private String expectedSolution;

    @Column(name = "grading_rubric", columnDefinition = "text")
    private String gradingRubric;

    @Column(name = "numerical_expected_value", length = 100)
    private String numericalExpectedValue;

    @Column(name = "numerical_tolerance", length = 100)
    private String numericalTolerance;

    @Column(name = "numerical_unit", length = 60)
    private String numericalUnit;

    @CreationTimestamp
    @Column(name = "created_at")
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private ZonedDateTime updatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_status", nullable = false)
    private QuestionStatus questionStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_difficulty", nullable = false)
    private QuestionDifficulty questionDifficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_exam_model")
    private QuestionExamModel questionExamModel;

    @ManyToMany
    @JoinTable(name = "question_subtopics", joinColumns = @JoinColumn(name = "question_id"), inverseJoinColumns = @JoinColumn(name = "subtopic_id"))
    private Set<Subtopic> subtopics;
}
