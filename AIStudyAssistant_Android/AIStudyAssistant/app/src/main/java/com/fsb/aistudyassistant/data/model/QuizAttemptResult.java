package com.fsb.aistudyassistant.data.model;

import java.util.List;

public class QuizAttemptResult {
    public Long attemptId;
    public int score;
    public int total;
    public List<AnswerResult> answers;

    public static class AnswerResult {
        public Long questionId;
        public String selectedAnswer;
        public String correctAnswer;
        public boolean correct;
        public String explanation;
    }
}
