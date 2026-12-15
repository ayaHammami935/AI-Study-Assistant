package com.fsb.aistudyassistant.controller;

import com.fsb.aistudyassistant.dto.Dtos.NoteDto;
import com.fsb.aistudyassistant.dto.Dtos.NoteRequest;
import com.fsb.aistudyassistant.dto.Dtos.SubjectDto;
import com.fsb.aistudyassistant.dto.Dtos.SubjectRequest;
import com.fsb.aistudyassistant.security.SecurityUtil;
import com.fsb.aistudyassistant.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class NoteController {
    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/notes")
    public List<NoteDto> list(@RequestParam(name = "q", required = false) String q,
                              @RequestParam(name = "subjectId", required = false) Long subjectId) {
        return noteService.list(SecurityUtil.currentUserId(), q, subjectId);
    }

    @GetMapping("/notes/{id}")
    public NoteDto get(@PathVariable("id") Long id) {
        return noteService.get(SecurityUtil.currentUserId(), id);
    }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public NoteDto create(@Valid @RequestBody NoteRequest r) {
        return noteService.create(SecurityUtil.currentUserId(), r);
    }

    @PutMapping("/notes/{id}")
    public NoteDto update(@PathVariable("id") Long id, @Valid @RequestBody NoteRequest r) {
        return noteService.update(SecurityUtil.currentUserId(), id, r);
    }

    @DeleteMapping("/notes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        noteService.delete(SecurityUtil.currentUserId(), id);
    }

    @GetMapping("/subjects")
    public List<SubjectDto> subjects() {
        return noteService.listSubjects(SecurityUtil.currentUserId());
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectDto createSubject(@Valid @RequestBody SubjectRequest r) {
        return noteService.createSubject(SecurityUtil.currentUserId(), r);
    }

    @DeleteMapping("/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable("id") Long id) {
        noteService.deleteSubject(SecurityUtil.currentUserId(), id);
    }
}
