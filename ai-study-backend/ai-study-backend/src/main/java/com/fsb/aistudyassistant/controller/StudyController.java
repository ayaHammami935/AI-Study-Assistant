package com.fsb.aistudyassistant.controller;

import com.fsb.aistudyassistant.dto.Dtos.AttemptRequest;
import com.fsb.aistudyassistant.dto.Dtos.AttemptResult;
import com.fsb.aistudyassistant.dto.Dtos.FlashcardDto;
import com.fsb.aistudyassistant.dto.Dtos.MasteredRequest;
import com.fsb.aistudyassistant.dto.Dtos.PomodoroRequest;
import com.fsb.aistudyassistant.dto.Dtos.StatsDto;
import com.fsb.aistudyassistant.security.SecurityUtil;
import com.fsb.aistudyassistant.service.FlashcardService;
import com.fsb.aistudyassistant.service.PomodoroService;
import com.fsb.aistudyassistant.service.QuizService;
import com.fsb.aistudyassistant.service.StatsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Quiz (correction), flashcards, statistiques et Pomodoro. */
@RestController
@RequestMapping("/api")
public class StudyController {
    private final QuizService quizService;
    private final FlashcardService flashcardService;
    private final StatsService statsService;
    private final PomodoroService pomodoroService;

    public StudyController(QuizService quizService, FlashcardService flashcardService,
                           StatsService statsService, PomodoroService pomodoroService) {
        this.quizService = quizService;
        this.flashcardService = flashcardService;
        this.statsService = statsService;
        this.pomodoroService = pomodoroService;
    }

    @PostMapping("/quizzes/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResult submitQuiz(@PathVariable("id") Long id, @Valid @RequestBody AttemptRequest r) {
        return quizService.submit(SecurityUtil.currentUserId(), id, r);
    }

    @PatchMapping("/flashcards/{id}/mastered")
    public FlashcardDto mastered(@PathVariable("id") Long id, @RequestBody MasteredRequest r) {
        return flashcardService.setMastered(SecurityUtil.currentUserId(), id, r.mastered());
    }

    @GetMapping("/stats")
    public StatsDto stats() {
        return statsService.compute(SecurityUtil.currentUserId());
    }

    @PostMapping("/pomodoro/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public void saveSession(@Valid @RequestBody PomodoroRequest r) {
        pomodoroService.save(SecurityUtil.currentUserId(), r);
    }
}
