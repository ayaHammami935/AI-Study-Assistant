package com.fsb.aistudyassistant.data.model;

public class QuizRequest {
    public Long noteId;
    public int numQuestions;
    public QuizRequest(Long noteId, int numQuestions) { this.noteId = noteId; this.numQuestions = numQuestions; }
}
