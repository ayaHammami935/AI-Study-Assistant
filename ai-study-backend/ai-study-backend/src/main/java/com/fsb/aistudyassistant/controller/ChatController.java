
package com.fsb.aistudyassistant.controller;

import com.fsb.aistudyassistant.dto.Dtos.ChatRequest;
import com.fsb.aistudyassistant.dto.Dtos.ChatResponse;
import com.fsb.aistudyassistant.dto.Dtos.ConversationDto;
import com.fsb.aistudyassistant.dto.Dtos.MessageDto;
import com.fsb.aistudyassistant.security.SecurityUtil;
import com.fsb.aistudyassistant.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    // Envoyer un message à Gemini
    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatResponse sendMessage(
            @Valid @RequestBody ChatRequest request) {
        return chatService.sendMessage(
                SecurityUtil.currentUserId(),
                request);
    }

    // Récupérer les conversations d'une note
    @GetMapping("/notes/{noteId}/conversations")
    public List<ConversationDto> getConversations(
            @PathVariable Long noteId) {
        return chatService.getConversations(
                SecurityUtil.currentUserId(),
                noteId);
    }

    // Récupérer l'historique d'une conversation
    @GetMapping("/conversations/{conversationId}/messages")
    public List<MessageDto> getMessages(
            @PathVariable Long conversationId) {
        return chatService.getMessages(
                SecurityUtil.currentUserId(),
                conversationId);
    }

    @DeleteMapping("/conversations/{conversationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteConversation(
            @PathVariable Long conversationId) {

        chatService.deleteConversation(
                SecurityUtil.currentUserId(),
                conversationId);
    }
}
