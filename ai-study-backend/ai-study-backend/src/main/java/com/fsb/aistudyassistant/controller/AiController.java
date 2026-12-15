package com.fsb.aistudyassistant.controller;

import com.fsb.aistudyassistant.dto.Dtos.DeckDto;
import com.fsb.aistudyassistant.dto.Dtos.FlashcardRequest;
import com.fsb.aistudyassistant.dto.Dtos.QuizDto;
import com.fsb.aistudyassistant.dto.Dtos.QuizRequest;
import com.fsb.aistudyassistant.dto.Dtos.SummarizeRequest;
import com.fsb.aistudyassistant.dto.Dtos.SummaryDto;
import com.fsb.aistudyassistant.security.SecurityUtil;
import com.fsb.aistudyassistant.service.AiService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/summarize")
    @ResponseStatus(HttpStatus.CREATED)
    public SummaryDto summarize(@Valid @RequestBody SummarizeRequest r) {
        return aiService.summarize(SecurityUtil.currentUserId(), r);
    }

    @PostMapping("/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizDto quiz(@Valid @RequestBody QuizRequest r) {
        return aiService.generateQuiz(SecurityUtil.currentUserId(), r);
    }

    @PostMapping("/flashcards")
    @ResponseStatus(HttpStatus.CREATED)
    public DeckDto flashcards(@Valid @RequestBody FlashcardRequest r) {
        return aiService.generateFlashcards(SecurityUtil.currentUserId(), r);
    }
}
