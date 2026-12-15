package com.fsb.aistudyassistant.service;

import java.util.List;

/** Matiere envoyee a l'IA en plus du texte de la note. */
public final class AiMaterial {
    private AiMaterial() { }

    /** Fichier envoye tel quel a Gemini (image ou PDF). */
    public record Media(String fileName, String mimeType, byte[] data) { }

    /**
     * @param media         images et PDF a envoyer en pieces jointes de la requete
     * @param extractedText texte extrait des fichiers Word / PowerPoint / Excel / texte
     * @param used          noms des fichiers utilises
     * @param skipped       fichiers ignores, avec la raison
     */
    public record Result(List<Media> media, String extractedText, List<String> used, List<String> skipped) { }
}
