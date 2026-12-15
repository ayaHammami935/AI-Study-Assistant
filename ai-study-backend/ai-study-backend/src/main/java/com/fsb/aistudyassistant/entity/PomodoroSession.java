package com.fsb.aistudyassistant.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "pomodoro_sessions")
@Getter @Setter @NoArgsConstructor
public class PomodoroSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int workDuration;

    @Column(nullable = false)
    private int breakDuration;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @Column(nullable = false)
    private boolean completed;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;
}
