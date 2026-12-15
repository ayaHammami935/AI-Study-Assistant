package com.fsb.aistudyassistant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Tous les objets JSON echanges avec l'application Android (voir README du
 * projet Android).
 */
public final class Dtos {
        private Dtos() {
        }

        // ---------- Auth ----------
        public record RegisterRequest(
                        @NotBlank @Size(max = 100) String firstName,
                        @NotBlank @Size(max = 100) String lastName,
                        @NotBlank @Email String email,
                        @NotBlank @Size(min = 8, max = 72) String password) {
        }

        public record LoginRequest(@NotBlank String email, @NotBlank String password) {
        }

        public record RefreshRequest(@NotBlank String refreshToken) {
        }

        public record AuthResponse(String accessToken, String refreshToken) {
        }

        // ---------- Notes & matieres ----------
        public record NoteRequest(@NotBlank @Size(max = 255) String title, String content, Long subjectId) {
        }

        public record NoteDto(Long id, String title, String content, Long subjectId, String subjectName,
                        LocalDateTime createdAt, LocalDateTime updatedAt) {
        }

        public record SubjectRequest(@NotBlank @Size(max = 150) String name, @Size(max = 7) String color) {
        }

        public record SubjectDto(Long id, String name, String color) {
        }

        public record AttachmentDto(Long id, String fileName, String contentType, long size,
                        LocalDateTime createdAt) {
        }

        // ---------- IA ----------
        public record SummarizeRequest(@NotNull Long noteId, String level) {
        }

        public record SummaryDto(Long id, String content, String level, LocalDateTime generatedAt,
                        String notice) {
        }

        public record QuizRequest(@NotNull Long noteId, Integer numQuestions) {
        }

        public record QuizQuestionDto(Long id, String questionText, String optionA, String optionB,
                        String optionC, String optionD) {
        }

        public record QuizDto(Long id, String title, List<QuizQuestionDto> questions, String notice) {
        }

        public record FlashcardRequest(@NotNull Long noteId, Integer count) {
        }

        public record FlashcardDto(Long id, String question, String answer, boolean mastered) {
        }

        public record DeckDto(Long id, String title, List<FlashcardDto> cards, String notice) {
        }

        // ---------- Quiz / flashcards ----------
        public record AnswerItem(Long questionId, String selectedAnswer) {
        }

        public record AttemptRequest(@NotNull List<AnswerItem> answers) {
        }

        public record AnswerResult(Long questionId, String selectedAnswer, String correctAnswer,
                        boolean correct, String explanation) {
        }

        public record AttemptResult(Long attemptId, int score, int total, List<AnswerResult> answers) {
        }

        public record MasteredRequest(boolean mastered) {
        }

        // ---------- Chat avec Gemini ----------

        public record ChatRequest(
                        @NotNull Long noteId,
                        Long conversationId,
                        @NotBlank @Size(max = 10000) String message) {
        }

        public record ChatResponse(
                        Long conversationId,
                        String reply,
                        LocalDateTime createdAt) {
        }

        public record ConversationDto(
                        Long id,
                        String title,
                        LocalDateTime createdAt,
                        LocalDateTime updatedAt) {
        }

        public record MessageDto(
                        Long id,
                        String role,
                        String content,
                        LocalDateTime createdAt) {
        }

        // ---------- Stats / Pomodoro ----------
        public record StatsDto(int totalNotes, int totalQuizzes, double averageScore, int totalPomodoros,
                        int totalStudyMinutes, int totalFlashcardsMastered) {
        }

        public record PomodoroRequest(@Min(1) int workDuration, @Min(0) int breakDuration, boolean completed,
                        LocalDateTime startTime, LocalDateTime endTime) {
        }
}
