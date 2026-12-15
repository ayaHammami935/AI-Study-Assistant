package com.fsb.aistudyassistant.data.model;

public class NoteRequest {
    public String title;
    public String content;
    public Long subjectId;
    public NoteRequest(String title, String content, Long subjectId) {
        this.title = title; this.content = content; this.subjectId = subjectId;
    }
}
