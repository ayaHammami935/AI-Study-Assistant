package com.fsb.aistudyassistant.service;

import com.fsb.aistudyassistant.dto.Dtos.NoteDto;
import com.fsb.aistudyassistant.dto.Dtos.NoteRequest;
import com.fsb.aistudyassistant.dto.Dtos.SubjectDto;
import com.fsb.aistudyassistant.dto.Dtos.SubjectRequest;
import com.fsb.aistudyassistant.entity.Note;
import com.fsb.aistudyassistant.entity.Subject;
import com.fsb.aistudyassistant.exception.ApiException;
import com.fsb.aistudyassistant.repository.NoteRepository;
import com.fsb.aistudyassistant.repository.SubjectRepository;
import com.fsb.aistudyassistant.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class NoteService {
    private final NoteRepository noteRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final AttachmentService attachmentService;

    public NoteService(NoteRepository noteRepository, SubjectRepository subjectRepository,
                       UserRepository userRepository, AttachmentService attachmentService) {
        this.noteRepository = noteRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
        this.attachmentService = attachmentService;
    }

    // ---------- notes ----------
    @Transactional(readOnly = true)
    public List<NoteDto> list(Long userId, String q, Long subjectId) {
        String needle = (q == null || q.isBlank()) ? null : q.trim().toLowerCase(Locale.ROOT);
        return noteRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .filter(n -> subjectId == null
                        || (n.getSubject() != null && n.getSubject().getId().equals(subjectId)))
                .filter(n -> needle == null
                        || n.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                        || (n.getContent() != null && n.getContent().toLowerCase(Locale.ROOT).contains(needle)))
                .map(NoteService::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public NoteDto get(Long userId, Long id) {
        return toDto(requireOwned(userId, id));
    }

    public NoteDto create(Long userId, NoteRequest r) {
        Note note = new Note();
        note.setUser(userRepository.getReferenceById(userId));
        apply(note, userId, r);
        return toDto(noteRepository.save(note));
    }

    public NoteDto update(Long userId, Long id, NoteRequest r) {
        Note note = requireOwned(userId, id);
        apply(note, userId, r);
        return toDto(noteRepository.save(note));
    }

    public void delete(Long userId, Long id) {
        Note note = requireOwned(userId, id);
        attachmentService.deleteStoredFiles(note);
        noteRepository.delete(note);
    }

    private void apply(Note note, Long userId, NoteRequest r) {
        note.setTitle(r.title().trim());
        note.setContent(r.content() == null ? "" : r.content());
        if (r.subjectId() == null) {
            note.setSubject(null);
        } else {
            Subject s = subjectRepository.findByIdAndUserId(r.subjectId(), userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Matiere introuvable"));
            note.setSubject(s);
        }
    }

    private Note requireOwned(Long userId, Long id) {
        return noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note introuvable"));
    }

    public static NoteDto toDto(Note n) {
        Subject s = n.getSubject();
        return new NoteDto(n.getId(), n.getTitle(), n.getContent(),
                s == null ? null : s.getId(), s == null ? null : s.getName(),
                n.getCreatedAt(), n.getUpdatedAt());
    }

    // ---------- matieres ----------
    @Transactional(readOnly = true)
    public List<SubjectDto> listSubjects(Long userId) {
        return subjectRepository.findByUserIdOrderByNameAsc(userId).stream()
                .map(s -> new SubjectDto(s.getId(), s.getName(), s.getColor())).toList();
    }

    public SubjectDto createSubject(Long userId, SubjectRequest r) {
        Subject s = new Subject();
        s.setName(r.name().trim());
        if (r.color() != null && !r.color().isBlank()) s.setColor(r.color());
        s.setUser(userRepository.getReferenceById(userId));
        s = subjectRepository.save(s);
        return new SubjectDto(s.getId(), s.getName(), s.getColor());
    }

    /** Supprime la matiere ; les notes qui l'utilisaient sont conservees (sans matiere). */
    public void deleteSubject(Long userId, Long id) {
        Subject s = subjectRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Matiere introuvable"));
        for (Note n : noteRepository.findByUserIdAndSubjectId(userId, id)) {
            n.setSubject(null);
        }
        subjectRepository.delete(s);
    }
}
