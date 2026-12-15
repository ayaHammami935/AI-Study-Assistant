package com.fsb.aistudyassistant.controller;

import com.fsb.aistudyassistant.dto.Dtos.AttachmentDto;
import com.fsb.aistudyassistant.security.SecurityUtil;
import com.fsb.aistudyassistant.service.AttachmentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AttachmentController {
    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @GetMapping("/notes/{noteId}/attachments")
    public List<AttachmentDto> list(@PathVariable("noteId") Long noteId) {
        return attachmentService.list(SecurityUtil.currentUserId(), noteId);
    }

    @PostMapping(value = "/notes/{noteId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AttachmentDto upload(@PathVariable("noteId") Long noteId,
                                @RequestParam("file") MultipartFile file) {
        return attachmentService.upload(SecurityUtil.currentUserId(), noteId, file);
    }

    @GetMapping("/attachments/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable("id") Long id) {
        AttachmentService.Download d = attachmentService.download(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(d.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(d.data());
    }

    @DeleteMapping("/attachments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        attachmentService.delete(SecurityUtil.currentUserId(), id);
    }
}
