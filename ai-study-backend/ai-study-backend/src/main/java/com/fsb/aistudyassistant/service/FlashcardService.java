package com.fsb.aistudyassistant.service;

import com.fsb.aistudyassistant.dto.Dtos.FlashcardDto;
import com.fsb.aistudyassistant.entity.Flashcard;
import com.fsb.aistudyassistant.exception.ApiException;
import com.fsb.aistudyassistant.repository.FlashcardRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FlashcardService {
    private final FlashcardRepository flashcardRepository;

    public FlashcardService(FlashcardRepository flashcardRepository) {
        this.flashcardRepository = flashcardRepository;
    }

    public FlashcardDto setMastered(Long userId, Long cardId, boolean mastered) {
        Flashcard card = flashcardRepository.findById(cardId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Flashcard introuvable"));
        if (!card.getDeck().getNote().getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Flashcard introuvable");
        }
        card.setMastered(mastered);
        card = flashcardRepository.save(card);
        return new FlashcardDto(card.getId(), card.getQuestion(), card.getAnswer(), card.isMastered());
    }
}
