package com.fsb.aistudyassistant.data.model;

public class ChatRequest {

    private Long noteId;
    private Long conversationId;
    private String message;

    public ChatRequest(Long noteId, Long conversationId, String message) {
        this.noteId = noteId;
        this.conversationId = conversationId;
        this.message = message;
    }

    public Long getNoteId() {
        return noteId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getMessage() {
        return message;
    }
}
