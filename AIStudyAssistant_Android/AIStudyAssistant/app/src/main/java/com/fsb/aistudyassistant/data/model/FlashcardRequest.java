package com.fsb.aistudyassistant.data.model;

public class FlashcardRequest {
    public Long noteId;
    public int count;
    public FlashcardRequest(Long noteId, int count) { this.noteId = noteId; this.count = count; }
}
