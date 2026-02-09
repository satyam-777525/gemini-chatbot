package com.example.gemini.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class GeminiChatService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${gemini.api.key:${GEMINI_API_KEY:}}")
    private String apiKey;

    // Default to a commonly available Gemini model
    @Value("${gemini.model:gemini-2.0-flash}")
    private String model;

    // Use v1 API which supports current Gemini models
    private static final String GEMINI_ENDPOINT_TEMPLATE =
            "https://generativelanguage.googleapis.com/v1/models/%s:generateContent?key=%s";

    public String chat(String userMessage) {
        if (apiKey == null || apiKey.isBlank()) {
            return "Gemini API key is not configured. Please set GEMINI_API_KEY environment variable.";
        }

        String url = String.format(GEMINI_ENDPOINT_TEMPLATE, model, apiKey);

        Map<String, Object> body = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", userMessage)
                        ))
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    Map.class
            );

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return "Gemini API error: " + response.getStatusCode();
            }

            Object text = ((Map<?, ?>) ((Map<?, ?>) ((List<?>) response.getBody().get("candidates")).get(0))
                    .get("content"))
                    .get("parts");

            if (text instanceof List<?> parts && !parts.isEmpty()) {
                Object first = parts.get(0);
                if (first instanceof Map<?, ?> firstMap && firstMap.get("text") != null) {
                    return String.valueOf(firstMap.get("text"));
                }
            }

            return "Gemini returned a response, but it could not be parsed.";
        } catch (Exception e) {
            return "Failed to call Gemini API: " + e.getMessage();
        }
    }
}

