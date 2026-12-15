package com.fsb.aistudyassistant.data.model;

public class ChatResponse {

    private Long conversationId;
    private String reply;
    private String createdAt;

    public Long getConversationId() {
        return conversationId;
    }

    public String getReply() {
        return reply;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
