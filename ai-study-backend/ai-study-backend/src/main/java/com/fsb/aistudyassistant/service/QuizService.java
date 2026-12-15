package com.fsb.aistudyassistant.service;

import com.fsb.aistudyassistant.dto.Dtos.AnswerItem;
import com.fsb.aistudyassistant.dto.Dtos.AnswerResult;
import com.fsb.aistudyassistant.dto.Dtos.AttemptRequest;
import com.fsb.aistudyassistant.dto.Dtos.AttemptResult;
import com.fsb.aistudyassistant.entity.Quiz;
import com.fsb.aistudyassistant.entity.QuizAnswer;
import com.fsb.aistudyassistant.entity.QuizAttempt;
import com.fsb.aistudyassistant.entity.QuizQuestion;
import com.fsb.aistudyassistant.exception.ApiException;
import com.fsb.aistudyassistant.repository.QuizAttemptRepository;
import com.fsb.aistudyassistant.repository.QuizRepository;
import com.fsb.aistudyassistant.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class QuizService {
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;
    private final UserRepository userRepository;

    public QuizService(QuizRepository quizRepository, QuizAttemptRepository attemptRepository,
                       UserRepository userRepository) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.userRepository = userRepository;
    }

    public AttemptResult submit(Long userId, Long quizId, AttemptRequest request) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quiz introuvable"));
        if (!quiz.getNote().getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Quiz introuvable");
        }

        Map<Long, String> selected = new HashMap<>();
        for (AnswerItem item : request.answers()) {
            if (item.questionId() != null && item.selectedAnswer() != null) {
                selected.put(item.questionId(), item.selectedAnswer().trim().toUpperCase());
            }
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setUser(userRepository.getReferenceById(userId));
        attempt.setQuiz(quiz);

        List<AnswerResult> results = new ArrayList<>();
        int score = 0;
        for (QuizQuestion q : quiz.getQuestions()) {
            String choice = selected.get(q.getId());
            boolean correct = q.getCorrectAnswer().equals(choice);
            if (correct) score++;

            QuizAnswer qa = new QuizAnswer();
            qa.setQuestionId(q.getId());
            qa.setSelectedAnswer(choice);
            qa.setCorrect(correct);
            qa.setAttempt(attempt);
            attempt.getAnswers().add(qa);

            results.add(new AnswerResult(q.getId(), choice, q.getCorrectAnswer(), correct, q.getExplanation()));
        }
        attempt.setScore(score);
        attempt.setTotal(quiz.getQuestions().size());
        attempt = attemptRepository.save(attempt);

        return new AttemptResult(attempt.getId(), score, attempt.getTotal(), results);
    }
}
