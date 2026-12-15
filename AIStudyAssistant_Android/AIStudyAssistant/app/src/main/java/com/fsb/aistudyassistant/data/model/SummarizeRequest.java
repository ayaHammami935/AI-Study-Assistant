package com.fsb.aistudyassistant.data.model;

public class SummarizeRequest {
    public Long noteId;
    public String level; // "brief" | "standard" | "detailed"
    public SummarizeRequest(Long noteId, String level) { this.noteId = noteId; this.level = level; }
}
