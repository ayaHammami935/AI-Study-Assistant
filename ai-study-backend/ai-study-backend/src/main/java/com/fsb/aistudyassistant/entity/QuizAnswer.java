package com.fsb.aistudyassistant.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "quiz_answers")
@Getter @Setter @NoArgsConstructor
public class QuizAnswer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 1)
    private String selectedAnswer;

    @Column(nullable = false)
    private boolean correct;

    /** Id simple (sans cle etrangere) pour eviter les conflits de suppression en cascade. */
    @Column(nullable = false)
    private Long questionId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "attempt_id")
    private QuizAttempt attempt;
}
