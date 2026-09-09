package com.unifan.FullStackTDE.model;

import com.unifan.FullStackTDE.model.enums.QuestionContentType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "question_alternatives")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionAlternative {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false)
    private QuestionContentType contentType;

    @Column(nullable = false)
    private Boolean correct;
}
