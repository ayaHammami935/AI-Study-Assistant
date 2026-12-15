package com.fsb.aistudyassistant.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "attachments")
@Getter @Setter @NoArgsConstructor
public class Attachment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom d'origine affiche a l'utilisateur. */
    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    private long size;

    /** Nom genere (UUID) du fichier sur le disque : jamais le nom envoye par le client. */
    @Column(nullable = false, unique = true, length = 100)
    private String storedName;

    @ManyToOne(optional = false)
    @JoinColumn(name = "note_id")
    private Note note;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
