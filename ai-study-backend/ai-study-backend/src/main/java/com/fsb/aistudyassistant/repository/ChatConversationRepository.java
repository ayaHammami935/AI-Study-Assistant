
package com.fsb.aistudyassistant.repository;

import com.fsb.aistudyassistant.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository
        extends JpaRepository<ChatConversation, Long> {

    List<ChatConversation> findByUserIdAndNoteIdOrderByUpdatedAtDesc(
            Long userId, Long noteId
    );

    Optional<ChatConversation> findByIdAndUserId(
            Long id, Long userId
    );

    Optional<ChatConversation> findByIdAndUserIdAndNoteId(
            Long id, Long userId, Long noteId
    );
}
