package com.fsb.aistudyassistant.service;

import com.fsb.aistudyassistant.dto.Dtos.StatsDto;
import com.fsb.aistudyassistant.entity.PomodoroSession;
import com.fsb.aistudyassistant.entity.QuizAttempt;
import com.fsb.aistudyassistant.repository.FlashcardRepository;
import com.fsb.aistudyassistant.repository.NoteRepository;
import com.fsb.aistudyassistant.repository.PomodoroSessionRepository;
import com.fsb.aistudyassistant.repository.QuizAttemptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StatsService {
    private final NoteRepository noteRepository;
    private final QuizAttemptRepository attemptRepository;
    private final PomodoroSessionRepository pomodoroRepository;
    private final FlashcardRepository flashcardRepository;

    public StatsService(NoteRepository noteRepository, QuizAttemptRepository attemptRepository,
                        PomodoroSessionRepository pomodoroRepository, FlashcardRepository flashcardRepository) {
        this.noteRepository = noteRepository;
        this.attemptRepository = attemptRepository;
        this.pomodoroRepository = pomodoroRepository;
        this.flashcardRepository = flashcardRepository;
    }

    public StatsDto compute(Long userId) {
        List<QuizAttempt> attempts = attemptRepository.findByUserId(userId);
        double avg = attempts.stream()
                .filter(a -> a.getTotal() > 0)
                .mapToDouble(a -> a.getScore() * 100.0 / a.getTotal())
                .average().orElse(0.0);
        avg = Math.round(avg * 10.0) / 10.0;

        List<PomodoroSession> sessions = pomodoroRepository.findByUserIdAndCompletedTrue(userId);
        int minutes = sessions.stream().mapToInt(PomodoroSession::getWorkDuration).sum();

        return new StatsDto(
                (int) noteRepository.countByUserId(userId),
                attempts.size(),
                avg,
                sessions.size(),
                minutes,
                (int) flashcardRepository.countMasteredByUser(userId));
    }
}
