package com.fsb.aistudyassistant.repository;

import com.fsb.aistudyassistant.entity.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {
    @Query("SELECT COUNT(f) FROM Flashcard f WHERE f.mastered = true AND f.deck.note.user.id = :userId")
    long countMasteredByUser(@Param("userId") Long userId);
}
