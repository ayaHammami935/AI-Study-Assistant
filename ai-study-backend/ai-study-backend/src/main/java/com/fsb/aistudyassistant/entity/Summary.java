package com.fsb.aistudyassistant.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "summaries")
@Getter @Setter @NoArgsConstructor
public class Summary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    @Column(nullable = false, length = 20)
    private String level;

    @ManyToOne(optional = false)
    @JoinColumn(name = "note_id")
    private Note note;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime generatedAt;
}
