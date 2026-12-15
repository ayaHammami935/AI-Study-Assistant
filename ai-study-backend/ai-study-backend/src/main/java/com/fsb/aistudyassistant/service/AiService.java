package com.fsb.aistudyassistant.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fsb.aistudyassistant.dto.Dtos.*;
import com.fsb.aistudyassistant.entity.*;
import com.fsb.aistudyassistant.exception.ApiException;
import com.fsb.aistudyassistant.repository.FlashcardDeckRepository;
import com.fsb.aistudyassistant.repository.NoteRepository;
import com.fsb.aistudyassistant.repository.QuizRepository;
import com.fsb.aistudyassistant.repository.SummaryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * L'IA utilise le texte de la note ET ses pieces jointes (photos, PDF, Word, PowerPoint, Excel, texte).
 * Volontairement SANS @Transactional : l'appel Gemini peut durer plusieurs secondes
 * et ne doit pas garder une connexion MySQL ouverte.
 */
@Service
public class AiService {
    private static final Set<String> LETTERS = Set.of("A", "B", "C", "D");
    private static final String SOURCES_HINT =
            "Le cours peut etre fourni sous forme de texte, de photos (cours manuscrit, tableau, schema, "
                    + "capture d'ecran) ou de documents PDF : lis-les attentivement et utilise leur contenu. ";

    private final NoteRepository noteRepository;
    private final SummaryRepository summaryRepository;
    private final QuizRepository quizRepository;
    private final FlashcardDeckRepository deckRepository;
    private final AttachmentService attachmentService;
    private final GeminiService gemini;
    private final ObjectMapper mapper;
    private final int maxChars;

    /** Tout ce qu'il faut pour construire une requete Gemini a partir d'une note. */
    private record Prepared(Note note, String text, List<AiMaterial.Media> media, String notice) { }

    public AiService(NoteRepository noteRepository, SummaryRepository summaryRepository,
                     QuizRepository quizRepository, FlashcardDeckRepository deckRepository,
                     AttachmentService attachmentService, GeminiService gemini, ObjectMapper mapper,
                     @Value("${gemini.max-note-chars:20000}") int maxChars) {
        this.noteRepository = noteRepository;
        this.summaryRepository = summaryRepository;
        this.quizRepository = quizRepository;
        this.deckRepository = deckRepository;
        this.attachmentService = attachmentService;
        this.gemini = gemini;
        this.mapper = mapper;
        this.maxChars = maxChars;
    }

    // ---------------- Resume ----------------
    public SummaryDto summarize(Long userId, SummarizeRequest r) {
        Prepared p = prepare(userId, r.noteId());

        String level = r.level() == null ? "standard" : r.level().toLowerCase();
        String instruction;
        if ("brief".equals(level)) {
            instruction = "Fais un resume tres court : 5 lignes maximum.";
        } else if ("detailed".equals(level)) {
            instruction = "Fais un resume detaille et structure avec un plan en parties numerotees, "
                    + "les definitions importantes et les points a retenir.";
        } else {
            level = "standard";
            instruction = "Fais un resume clair : un court paragraphe puis une liste des points cles "
                    + "(chaque point commence par un tiret).";
        }
        String prompt = "Tu es un assistant pedagogique pour etudiants. " + SOURCES_HINT + instruction
                + " Reponds en francais, en texte simple sans symboles markdown (pas de ** ni de #)."
                + "\n\n" + p.text();

        String text = gemini.generate(prompt, p.media(), false).trim();

        Summary s = new Summary();
        s.setContent(text);
        s.setLevel(level);
        s.setNote(p.note());
        s = summaryRepository.save(s);
        return new SummaryDto(s.getId(), s.getContent(), s.getLevel(), s.getGeneratedAt(), p.notice());
    }

    // ---------------- Quiz ----------------
    public QuizDto generateQuiz(Long userId, QuizRequest r) {
        Prepared p = prepare(userId, r.noteId());
        int n = clamp(r.numQuestions(), 3, 15, 5);

        String prompt = "Tu es un professeur. " + SOURCES_HINT + "A partir du cours ci-dessous, cree exactement " + n
                + " questions a choix multiples (QCM) en francais, avec 4 options et UNE seule bonne reponse. "
                + "Reponds UNIQUEMENT avec du JSON valide de cette forme : "
                + "{\"questions\":[{\"questionText\":\"...\",\"optionA\":\"...\",\"optionB\":\"...\","
                + "\"optionC\":\"...\",\"optionD\":\"...\",\"correctAnswer\":\"A\","
                + "\"explanation\":\"courte explication de la bonne reponse\"}]}. "
                + "correctAnswer vaut A, B, C ou D. Varie la position de la bonne reponse."
                + "\n\n" + p.text();

        JsonNode root = parseJson(gemini.generate(prompt, p.media(), true));
        JsonNode list = root.isArray() ? root : root.path("questions");

        Quiz quiz = new Quiz();
        quiz.setTitle("Quiz : " + p.note().getTitle());
        quiz.setNote(p.note());
        for (JsonNode q : list) {
            String correct = q.path("correctAnswer").asText("").trim().toUpperCase();
            String text = q.path("questionText").asText("").trim();
            String a = q.path("optionA").asText("").trim();
            String b = q.path("optionB").asText("").trim();
            String c = q.path("optionC").asText("").trim();
            String d = q.path("optionD").asText("").trim();
            if (text.isEmpty() || a.isEmpty() || b.isEmpty() || c.isEmpty() || d.isEmpty()
                    || !LETTERS.contains(correct)) {
                continue; // question invalide generee par l'IA : on l'ignore
            }
            QuizQuestion qq = new QuizQuestion();
            qq.setQuestionText(text);
            qq.setOptionA(cut(a, 500));
            qq.setOptionB(cut(b, 500));
            qq.setOptionC(cut(c, 500));
            qq.setOptionD(cut(d, 500));
            qq.setCorrectAnswer(correct);
            qq.setExplanation(q.path("explanation").asText(null));
            qq.setQuiz(quiz);
            quiz.getQuestions().add(qq);
        }
        if (quiz.getQuestions().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "L'IA n'a pas produit de questions valides, reessaie");
        }
        quiz = quizRepository.save(quiz);

        List<QuizQuestionDto> dtos = quiz.getQuestions().stream()
                .map(q -> new QuizQuestionDto(q.getId(), q.getQuestionText(),
                        q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD()))
                .toList();
        return new QuizDto(quiz.getId(), quiz.getTitle(), dtos, p.notice());
    }

    // ---------------- Flashcards ----------------
    public DeckDto generateFlashcards(Long userId, FlashcardRequest r) {
        Prepared p = prepare(userId, r.noteId());
        int n = clamp(r.count(), 3, 30, 10);

        String prompt = "Tu es un professeur. " + SOURCES_HINT + "A partir du cours ci-dessous, cree " + n
                + " flashcards de revision en francais (une notion cle par carte, reponse courte et precise). "
                + "Reponds UNIQUEMENT avec du JSON valide de cette forme : "
                + "{\"cards\":[{\"question\":\"...\",\"answer\":\"...\"}]}."
                + "\n\n" + p.text();

        JsonNode root = parseJson(gemini.generate(prompt, p.media(), true));
        JsonNode list = root.isArray() ? root : root.path("cards");

        FlashcardDeck deck = new FlashcardDeck();
        deck.setTitle("Flashcards : " + p.note().getTitle());
        deck.setNote(p.note());
        for (JsonNode c : list) {
            String q = c.path("question").asText("").trim();
            String a = c.path("answer").asText("").trim();
            if (q.isEmpty() || a.isEmpty()) continue;
            Flashcard card = new Flashcard();
            card.setQuestion(q);
            card.setAnswer(a);
            card.setDeck(deck);
            deck.getCards().add(card);
        }
        if (deck.getCards().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "L'IA n'a pas produit de flashcards valides, reessaie");
        }
        deck = deckRepository.save(deck);

        List<FlashcardDto> dtos = deck.getCards().stream()
                .map(f -> new FlashcardDto(f.getId(), f.getQuestion(), f.getAnswer(), f.isMastered()))
                .toList();
        return new DeckDto(deck.getId(), deck.getTitle(), dtos, p.notice());
    }

    // ---------------- preparation de la matiere ----------------
    private Prepared prepare(Long userId, Long noteId) {
        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note introuvable"));
        String content = note.getContent() == null ? "" : note.getContent().trim();
        AiMaterial.Result material = attachmentService.loadForAi(noteId);
        String extracted = material.extractedText().trim();

        boolean enough = content.length() >= 20 || extracted.length() >= 20 || !material.media().isEmpty();
        if (!enough) {
            String msg = "La note est trop courte et n'a aucune piece jointe exploitable "
                    + "(photos, PDF, Word .docx, PowerPoint .pptx, Excel .xlsx, texte).";
            if (!material.skipped().isEmpty()) {
                msg += " Ignores : " + String.join(", ", material.skipped()) + ".";
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, msg);
        }

        StringBuilder text = new StringBuilder();
        if (!content.isEmpty()) {
            text.append("Texte de la note :\n").append(cut(content, maxChars));
        }
        if (!extracted.isEmpty()) {
            text.append("\n\n").append(cut(extracted, maxChars));
        }
        if (text.length() == 0) {
            text.append("(Le cours se trouve dans les documents et images fournis.)");
        }

        StringBuilder notice = new StringBuilder();
        if (!material.used().isEmpty()) {
            notice.append("Fichiers utilises par l'IA : ").append(String.join(", ", material.used())).append(". ");
        }
        if (!material.skipped().isEmpty()) {
            notice.append("Ignores : ").append(String.join(", ", material.skipped())).append(".");
        }
        String noticeText = notice.toString().trim();
        return new Prepared(note, text.toString(), material.media(), noticeText.isEmpty() ? null : noticeText);
    }

    // ---------------- utilitaires ----------------
    private JsonNode parseJson(String raw) {
        String s = raw.trim();
        int start = firstIndex(s.indexOf('{'), s.indexOf('['));
        int end = Math.max(s.lastIndexOf('}'), s.lastIndexOf(']'));
        if (start < 0 || end <= start) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Reponse IA invalide, reessaie");
        }
        try {
            return mapper.readTree(s.substring(start, end + 1));
        } catch (JsonProcessingException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Reponse IA invalide, reessaie");
        }
    }

    private static int firstIndex(int a, int b) {
        if (a < 0) return b;
        if (b < 0) return a;
        return Math.min(a, b);
    }

    private static int clamp(Integer value, int min, int max, int def) {
        if (value == null) return def;
        return Math.max(min, Math.min(max, value));
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
