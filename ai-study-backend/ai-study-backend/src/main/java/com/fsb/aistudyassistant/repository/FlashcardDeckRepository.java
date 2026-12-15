package com.fsb.aistudyassistant.repository;

import com.fsb.aistudyassistant.entity.FlashcardDeck;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlashcardDeckRepository extends JpaRepository<FlashcardDeck, Long> { }
