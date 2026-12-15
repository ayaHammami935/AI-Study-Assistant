package com.fsb.aistudyassistant.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "subjects")
@Getter @Setter @NoArgsConstructor
public class Subject {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 7)
    private String color = "#2E75B6";

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;
}
