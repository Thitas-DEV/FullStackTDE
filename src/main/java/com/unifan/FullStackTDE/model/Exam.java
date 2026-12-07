package com.unifan.FullStackTDE.model;

import com.unifan.FullStackTDE.model.enums.ExamStatus;
import com.unifan.FullStackTDE.model.enums.ExamType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.ZonedDateTime;

@Entity
@Table(name = "exam")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deadline_id")
    private ExamDeadline deadline;

    @CreationTimestamp
    @Column(name = "created_at")
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private ZonedDateTime updatedAt;

    @Column(name = "approved_at")
    private ZonedDateTime approvedAt;

    @Column(name = "exam_date")
    private ZonedDateTime examDate;

    @Column(nullable = false)
    private Integer semester;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_type", nullable = false)
    private ExamType examType;

    @Column(nullable = false)
    private Integer value;

    @Column(name = "max_score", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal maxScore = new BigDecimal("100.00");

    @Column(length = 100)
    private String cohort;

    @Column(length = 80)
    private String shift;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_status")
    @Builder.Default
    private ExamStatus status = ExamStatus.DRAFT;

    @Column(name = "review_feedback", columnDefinition = "text")
    private String reviewFeedback;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private ZonedDateTime reviewedAt;

    @Column(name = "revision_count")
    @Builder.Default
    private Integer revisionCount = 0;

    @Column(name = "mcq_count", nullable = false)
    @Builder.Default
    private Integer mcqCount = 0;

    @Column(name = "open_questions_count", nullable = false)
    @Builder.Default
    private Integer openQuestionsCount = 0;
}
