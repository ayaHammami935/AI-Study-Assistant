package com.fsb.aistudyassistant.service;

import com.fsb.aistudyassistant.dto.Dtos.AttachmentDto;
import com.fsb.aistudyassistant.entity.Attachment;
import com.fsb.aistudyassistant.entity.Note;
import com.fsb.aistudyassistant.exception.ApiException;
import com.fsb.aistudyassistant.repository.AttachmentRepository;
import com.fsb.aistudyassistant.repository.NoteRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Photos et fichiers joints aux notes. Stockes sur disque, metadonnees en base. */
@Slf4j
@Service
@Transactional
public class AttachmentService {
    private static final int MAX_PER_NOTE = 20;
    /** Gemini : 20 Mo par requete (base64 inclus) -> on envoie au maximum 10 Mo de fichiers bruts. */
    private static final long MAX_AI_BYTES = 10L * 1024 * 1024;
    private static final int MAX_AI_MEDIA = 10;
    private static final long MAX_AI_TEXT_FILE = 2L * 1024 * 1024;
    private static final int MAX_AI_TEXT_CHARS = 60_000;

    /** Extensions autorisees -> type MIME impose par le serveur (on ne fait pas confiance au client). */
    private static final Map<String, String> TYPES = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"),
            Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"),
            Map.entry("pdf", "application/pdf"),
            Map.entry("txt", "text/plain"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));

    public record Download(String fileName, String contentType, byte[] data) { }

    private final AttachmentRepository attachmentRepository;
    private final NoteRepository noteRepository;
    private final Path root;

    public AttachmentService(AttachmentRepository attachmentRepository, NoteRepository noteRepository,
                             @Value("${app.upload-dir:${user.home}/ai-study-uploads}") String uploadDir) {
        this.attachmentRepository = attachmentRepository;
        this.noteRepository = noteRepository;
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de creer le dossier d'upload : " + root, e);
        }
        log.info("Dossier des pieces jointes : {}", root);
    }

    @Transactional(readOnly = true)
    public List<AttachmentDto> list(Long userId, Long noteId) {
        requireNote(userId, noteId);
        return attachmentRepository.findByNoteIdOrderByIdAsc(noteId).stream()
                .map(AttachmentService::toDto).toList();
    }

    public AttachmentDto upload(Long userId, Long noteId, MultipartFile file) {
        Note note = requireNote(userId, noteId);
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Fichier vide");
        }
        if (attachmentRepository.countByNoteId(noteId) >= MAX_PER_NOTE) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Maximum " + MAX_PER_NOTE + " pieces jointes par note");
        }

        String name = cleanName(file.getOriginalFilename());
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        String type = TYPES.get(ext);
        if (type == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Type de fichier non autorise (images, PDF, Word, PowerPoint, Excel, texte)");
        }

        String stored = UUID.randomUUID() + "." + ext;
        Path target = root.resolve(stored).normalize();
        if (!target.startsWith(root)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Nom de fichier invalide");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("Echec ecriture du fichier", e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Impossible d'enregistrer le fichier");
        }

        Attachment a = new Attachment();
        a.setFileName(name);
        a.setContentType(type);
        a.setSize(file.getSize());
        a.setStoredName(stored);
        a.setNote(note);
        return toDto(attachmentRepository.save(a));
    }

    @Transactional(readOnly = true)
    public Download download(Long userId, Long attachmentId) {
        Attachment a = requireAttachment(userId, attachmentId);
        try {
            byte[] data = Files.readAllBytes(root.resolve(a.getStoredName()).normalize());
            return new Download(a.getFileName(), a.getContentType(), data);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Fichier introuvable sur le serveur");
        }
    }

    public void delete(Long userId, Long attachmentId) {
        Attachment a = requireAttachment(userId, attachmentId);
        deleteFile(a.getStoredName());
        attachmentRepository.delete(a);
    }

    /** Appele quand une note est supprimee : efface ses fichiers du disque (les lignes SQL partent en cascade). */
    public void deleteStoredFiles(Note note) {
        for (Attachment a : note.getAttachments()) {
            deleteFile(a.getStoredName());
        }
    }


    /**
     * Prepare les pieces jointes d'une note pour l'IA : images et PDF envoyes tels quels a Gemini,
     * Word/PowerPoint/Excel/texte convertis en texte. Ce qui ne peut pas etre utilise est signale dans "skipped".
     */
    @Transactional(readOnly = true)
    public AiMaterial.Result loadForAi(Long noteId) {
        List<AiMaterial.Media> media = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        List<String> used = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        long total = 0;

        for (Attachment a : attachmentRepository.findByNoteIdOrderByIdAsc(noteId)) {
            String name = a.getFileName();
            String type = a.getContentType();
            String stored = a.getStoredName();
            String ext = stored.substring(stored.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            Path path = root.resolve(stored).normalize();
            try {
                long size = Files.size(path);
                if (type.equals("image/jpeg") || type.equals("image/png") || type.equals("image/webp")
                        || type.equals("image/gif") || type.equals("application/pdf")) {
                    if (media.size() >= MAX_AI_MEDIA) { skipped.add(name + " (trop de fichiers)"); continue; }
                    if (size > MAX_AI_BYTES) { skipped.add(name + " (trop volumineux pour l'IA)"); continue; }
                    byte[] data = Files.readAllBytes(path);
                    String mime = type;
                    if (type.equals("image/gif")) {
                        data = gifToPng(data);
                        mime = "image/png";
                        if (data == null) { skipped.add(name + " (image illisible)"); continue; }
                    }
                    if (total + data.length > MAX_AI_BYTES) { skipped.add(name + " (trop volumineux pour l'IA)"); continue; }
                    total += data.length;
                    media.add(new AiMaterial.Media(name, mime, data));
                    used.add(name);
                } else if (type.equals("text/plain")) {
                    if (size > MAX_AI_TEXT_FILE) { skipped.add(name + " (texte trop volumineux)"); continue; }
                    appendText(text, name, new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
                    used.add(name);
                } else if (ext.equals("docx") || ext.equals("pptx") || ext.equals("xlsx")) {
                    String extracted = DocumentTextExtractor.extract(path, ext);
                    if (extracted.isBlank()) { skipped.add(name + " (aucun texte trouve)"); continue; }
                    appendText(text, name, extracted);
                    used.add(name);
                } else {
                    skipped.add(name + " (ancien format .doc/.ppt/.xls : enregistre-le en .docx, .pptx, .xlsx ou PDF)");
                }
            } catch (IOException e) {
                log.warn("Piece jointe illisible pour l'IA : {}", name);
                skipped.add(name + " (illisible)");
            }
        }
        return new AiMaterial.Result(media, text.toString(), used, skipped);
    }

    private static void appendText(StringBuilder sb, String fileName, String content) {
        String c = content.length() > MAX_AI_TEXT_CHARS ? content.substring(0, MAX_AI_TEXT_CHARS) : content;
        sb.append("=== Contenu du fichier \"").append(fileName).append("\" ===\n").append(c.trim()).append("\n\n");
    }

    private static byte[] gifToPng(byte[] gif) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(gif));
            if (img == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    // ---------- utilitaires ----------
    private void deleteFile(String storedName) {
        try {
            Files.deleteIfExists(root.resolve(storedName).normalize());
        } catch (IOException e) {
            log.warn("Impossible de supprimer {}", storedName);
        }
    }

    private Note requireNote(Long userId, Long noteId) {
        return noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note introuvable"));
    }

    private Attachment requireAttachment(Long userId, Long id) {
        Attachment a = attachmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Piece jointe introuvable"));
        if (!a.getNote().getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Piece jointe introuvable");
        }
        return a;
    }

    private static String cleanName(String original) {
        String name = original == null ? "" : original;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isEmpty()) name = "fichier";
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private static AttachmentDto toDto(Attachment a) {
        return new AttachmentDto(a.getId(), a.getFileName(), a.getContentType(), a.getSize(), a.getCreatedAt());
    }
}
