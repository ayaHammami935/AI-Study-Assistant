package com.fsb.aistudyassistant.data.model;

public class PomodoroSessionRequest {
    public int workDuration;
    public int breakDuration;
    public boolean completed;
    public String startTime; // ISO: 2026-12-10T14:30:00
    public String endTime;
    public PomodoroSessionRequest(int work, int brk, boolean completed, String start, String end) {
        this.workDuration = work; this.breakDuration = brk; this.completed = completed;
        this.startTime = start; this.endTime = end;
    }
}
