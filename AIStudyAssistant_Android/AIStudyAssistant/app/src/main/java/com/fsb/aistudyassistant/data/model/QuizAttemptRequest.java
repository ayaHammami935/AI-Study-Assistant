package com.fsb.aistudyassistant.data.model;

import java.util.List;

public class QuizAttemptRequest {
    public List<Item> answers;
    public QuizAttemptRequest(List<Item> answers) { this.answers = answers; }

    public static class Item {
        public Long questionId;
        public String selectedAnswer; // "A" | "B" | "C" | "D"
        public Item(Long questionId, String selectedAnswer) {
            this.questionId = questionId; this.selectedAnswer = selectedAnswer;
        }
    }
}
