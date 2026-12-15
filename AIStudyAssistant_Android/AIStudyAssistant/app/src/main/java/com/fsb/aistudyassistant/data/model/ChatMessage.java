package com.fsb.aistudyassistant.data.model;

public class ChatMessage {

    private Long id;
    private String role;
    private String content;
    private String createdAt;

    public Long getId() {
        return id;
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
