package com.fsb.aistudyassistant.repository;

import com.fsb.aistudyassistant.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByNoteIdOrderByIdAsc(Long noteId);
    long countByNoteId(Long noteId);
}
