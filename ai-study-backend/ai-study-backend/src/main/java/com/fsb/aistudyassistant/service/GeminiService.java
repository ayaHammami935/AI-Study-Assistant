package com.fsb.aistudyassistant.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fsb.aistudyassistant.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Seul endroit qui parle a l'API Gemini. La cle reste sur le serveur, jamais dans l'application. */
@Slf4j
@Service
public class GeminiService {
    private final RestClient client;
    private final String apiKey;
    private final String model;

    public GeminiService(@Value("${gemini.api-key:}") String apiKey,
                         @Value("${gemini.model}") String model) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(120_000); // lire des images/PDF prend plus de temps
        this.client = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .requestFactory(factory)
                .build();
    }

    public String generate(String prompt, boolean json) {
        return generate(prompt, List.of(), json);
    }

    /**
     * @param media images / PDF envoyes avec la requete (avant le texte, comme le recommande Google)
     * @param json  true = demande une reponse JSON pure (quiz, flashcards)
     */
    public String generate(String prompt, List<AiMaterial.Media> media, boolean json) {
        if (apiKey.isEmpty() || apiKey.startsWith("COLLE_")) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "GEMINI_API_KEY non configuree sur le serveur");
        }
        List<Object> parts = new ArrayList<>();
        for (AiMaterial.Media m : media) {
            parts.add(Map.of("inline_data", Map.of(
                    "mime_type", m.mimeType(),
                    "data", Base64.getEncoder().encodeToString(m.data()))));
        }
        parts.add(Map.of("text", prompt));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("contents", List.of(Map.of("parts", parts)));
        if (json) {
            body.put("generationConfig", Map.of("responseMimeType", "application/json"));
        }

        JsonNode response;
        try {
            response = client.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            int code = e.getStatusCode().value();
            String detail = e.getResponseBodyAsString();
            log.warn("Gemini a repondu {} : {}", code,
                    detail.length() > 400 ? detail.substring(0, 400) : detail);
            if (code == 429) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Quota Gemini depasse, reessaie plus tard");
            }
            if (code == 413) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Fichiers trop volumineux pour Gemini");
            }
            if (code == 400 || code == 401 || code == 403 || code == 404) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Gemini a refuse la requete (" + code + ") : verifie GEMINI_API_KEY, GEMINI_MODEL et les fichiers joints");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Erreur Gemini (" + code + ")");
        } catch (ResourceAccessException e) {
            throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, "Gemini injoignable ou trop lent");
        }

        StringBuilder text = new StringBuilder();
        if (response != null) {
            for (JsonNode part : response.path("candidates").path(0).path("content").path("parts")) {
                if (part.has("text") && !part.path("thought").asBoolean(false)) {
                    text.append(part.path("text").asText());
                }
            }
        }
        if (text.toString().isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Reponse vide de Gemini, reessaie");
        }
        return text.toString();
    }
}
