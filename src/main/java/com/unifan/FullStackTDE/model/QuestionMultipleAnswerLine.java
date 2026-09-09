package com.unifan.FullStackTDE.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "question_multiple_answer_line")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionMultipleAnswerLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "roman_number", nullable = false, length = 10)
    private String romanNumber;

    @Column(nullable = false, columnDefinition = "text")
    private String content;
}
