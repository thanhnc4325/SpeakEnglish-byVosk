package com.speakup.server.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.speakup.server.service.DatabaseService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class GeminiClient {
    @ConfigProperty(name = "gemini.api.key", defaultValue = "")
    Optional<String> apiKey;

    @ConfigProperty(name = "gemini.model", defaultValue = "gemini-2.5-flash")
    String model;

    @Inject
    DatabaseService databaseService;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public boolean configured() {
        return apiKey.isPresent() && !apiKey.get().isBlank();
    }

    public String generate(String prompt) throws Exception {
        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/" + configuredModel() + ":generateContent";
        String body = mapper.writeValueAsString(Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("temperature", 0.35, "maxOutputTokens", 1024)
        ));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey.orElse(""))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Gemini error " + response.statusCode());
        }
        JsonNode text = mapper.readTree(response.body()).at("/candidates/0/content/parts/0/text");
        if (text.isMissingNode() || text.asText().isBlank()) {
            throw new IllegalStateException("Gemini returned empty response");
        }
        return text.asText().trim();
    }

    private String configuredModel() {
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT setting_value
                     FROM system_settings
                     WHERE setting_key = 'gemini_model'
                     """);
             ResultSet result = statement.executeQuery()) {
            if (result.next() && result.getString("setting_value") != null && !result.getString("setting_value").isBlank()) {
                return result.getString("setting_value").trim();
            }
        } catch (Exception ignored) {
        }
        return model == null || model.isBlank() ? "gemini-2.5-flash" : model;
    }
}
