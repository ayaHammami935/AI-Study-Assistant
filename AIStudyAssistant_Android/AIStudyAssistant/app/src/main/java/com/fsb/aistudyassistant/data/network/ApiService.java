
package com.fsb.aistudyassistant.data.network;

import com.fsb.aistudyassistant.data.model.*;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.*;
import com.fsb.aistudyassistant.data.model.ChatRequest;
import com.fsb.aistudyassistant.data.model.ChatResponse;
import com.fsb.aistudyassistant.data.model.Conversation;
import com.fsb.aistudyassistant.data.model.ChatMessage;
import retrofit2.http.DELETE;
public interface ApiService {

    // Auth
    @POST("api/auth/register")
    Call<AuthResponse> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    @POST("api/auth/refresh-token")
    Call<AuthResponse> refreshToken(@Body RefreshRequest request);

    // Notes
    @GET("api/notes")
    Call<List<Note>> getNotes(
            @Query("q") String query,
            @Query("subjectId") Long subjectId
    );

    @GET("api/notes/{id}")
    Call<Note> getNote(@Path("id") Long id);

    @POST("api/notes")
    Call<Note> createNote(@Body NoteRequest request);

    @PUT("api/notes/{id}")
    Call<Note> updateNote(@Path("id") Long id, @Body NoteRequest request);

    @DELETE("api/notes/{id}")
    Call<Void> deleteNote(@Path("id") Long id);

    @GET("api/subjects")
    Call<List<Subject>> getSubjects();

    @POST("api/subjects")
    Call<Subject> createSubject(@Body SubjectRequest request);

    // Attachments
    @GET("api/notes/{noteId}/attachments")
    Call<List<Attachment>> getAttachments(@Path("noteId") Long noteId);

    @Multipart
    @POST("api/notes/{noteId}/attachments")
    Call<Attachment> uploadAttachment(
            @Path("noteId") Long noteId,
            @Part MultipartBody.Part file
    );

    @GET("api/attachments/{id}/download")
    Call<okhttp3.ResponseBody> downloadAttachment(@Path("id") Long id);

    @DELETE("api/attachments/{id}")
    Call<Void> deleteAttachment(@Path("id") Long id);

    // IA
    @POST("api/ai/summarize")
    Call<SummaryResponse> summarize(@Body SummarizeRequest request);

    @POST("api/ai/quiz")
    Call<Quiz> generateQuiz(@Body QuizRequest request);

    @POST("api/ai/flashcards")
    Call<FlashcardDeck> generateFlashcards(@Body FlashcardRequest request);

    // Quiz, Flashcards, Stats, Pomodoro
    @POST("api/quizzes/{id}/attempts")
    Call<QuizAttemptResult> submitAttempt(
            @Path("id") Long quizId,
            @Body QuizAttemptRequest request
    );

    @PATCH("api/flashcards/{id}/mastered")
    Call<Flashcard> markMastered(
            @Path("id") Long flashcardId,
            @Body MasteredRequest request
    );

    @GET("api/stats")
    Call<StatsResponse> getStats();

    @POST("api/pomodoro/sessions")
    Call<Void> saveSession(@Body PomodoroSessionRequest request);


    // ---------- Chat avec Gemini ----------

    @POST("api/chat/messages")
    Call<ChatResponse> sendChatMessage(@Body ChatRequest request);

    @GET("api/chat/notes/{noteId}/conversations")
    Call<List<Conversation>> getConversations(
            @Path("noteId") Long noteId
    );

    @GET("api/chat/conversations/{conversationId}/messages")
    Call<List<ChatMessage>> getChatMessages(
            @Path("conversationId") Long conversationId
    );
    @DELETE("api/chat/conversations/{conversationId}")
    Call<Void> deleteConversation(
            @Path("conversationId") Long conversationId
    );

}
