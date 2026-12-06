package com.example.veb.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.StringJoiner;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import jakarta.annotation.PostConstruct;

@Service
public class OpenAiService {

    private static final Logger log = LoggerFactory.getLogger(OpenAiService.class);
    private static final long MAX_IMAGE_BYTES = 5L * 1024L * 1024L;

    @Value("${openrouter.api.key:}")
    private String apiKey;

    @Value("${openrouter.model:}")
    private String model;

    @Value("${spring.profiles.active:}")
    private String activeProfiles;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @PostConstruct
    public void init() {
        if (apiKey == null || apiKey.isBlank()) {
            String envKey = System.getenv("OPENROUTER_API_KEY");
            if (envKey != null && !envKey.isBlank()) {
                apiKey = envKey;
                log.info("OpenRouter API key loaded from environment variable OPENROUTER_API_KEY");
            } else {
                log.warn("OpenRouter API key is not configured. Set 'openrouter.api.key' or the OPENROUTER_API_KEY environment variable.");
            }
        }

        if (model == null || model.isBlank()) {
            log.warn("OpenRouter model is not configured. Set 'openrouter.model' to a vision-capable model.");
        }
    }

    public String generateLongDescription(String imagePath, String shortDescription, String tags) {
        validateConfiguration();
        Path path = validateImagePath(imagePath);
        byte[] imageBytes = readImageBytes(path);
        String contentType = detectContentType(path);
        String dataUrl = buildDataUrl(imageBytes, contentType);
        String prompt = buildPrompt(shortDescription, tags);
        String requestBody = buildOpenRouterRequest(prompt, dataUrl);

        JsonNode responseJson = sendOpenRouterRequest(requestBody);
        return parseOpenRouterResponse(responseJson);
    }

    private void validateConfiguration() {
        if (apiKey == null || apiKey.isBlank()) {
            log.error("OpenRouter API key is missing. Set 'openrouter.api.key' or OPENROUTER_API_KEY.");
            throw new IllegalStateException("OpenRouter API key is required.");
        }
        if (model == null || model.isBlank()) {
            log.error("OpenRouter model is missing. Set 'openrouter.model'.");
            throw new IllegalStateException("OpenRouter model is required.");
        }
    }

    private Path validateImagePath(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            throw new IllegalArgumentException("imagePath must not be null or blank.");
        }

        Path path = Path.of(imagePath);
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Image file does not exist: " + imagePath);
        }

        try {
            long size = Files.size(path);
            if (size > MAX_IMAGE_BYTES) {
                throw new IllegalArgumentException("Image file is too large. Maximum supported size is 5MB.");
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to read image size for: " + imagePath, e);
        }

        return path;
    }

    private byte[] readImageBytes(Path path) {
        try {
            return Files.readAllBytes(path);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read image file: " + path, e);
        }
    }

    private String detectContentType(Path path) {
        try {
            String contentType = Files.probeContentType(path);
            return (contentType == null || contentType.isBlank()) ? "image/jpeg" : contentType;
        } catch (Exception e) {
            log.warn("Could not detect image content type for {}. Defaulting to image/jpeg.", path, e);
            return "image/jpeg";
        }
    }

    private String buildDataUrl(byte[] imageBytes, String contentType) {
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        return "data:" + contentType + ";base64," + base64Image;
    }

    private String buildPrompt(String shortDescription, String tags) {
        StringJoiner prompt = new StringJoiner(" ");
        prompt.add("Generate a concise description of the image provided in the image_url field.");
        prompt.add("Use one sentence or two sentences maximum.");
        prompt.add("Do not include any extra commentary or formatting.");

        if (shortDescription != null && !shortDescription.isBlank()) {
            prompt.add("Short description:");
            prompt.add(shortDescription.trim());
        }

        if (tags != null && !tags.isBlank()) {
            prompt.add("Tags:");
            prompt.add(tags.trim());
        }

        return prompt.toString();
    }

    private String buildOpenRouterRequest(String prompt, String dataUrl) {
        ObjectNode requestJson = objectMapper.createObjectNode();
        requestJson.put("model", model);

        ArrayNode messages = objectMapper.createArrayNode();
        ObjectNode userMessage = objectMapper.createObjectNode();
        userMessage.put("role", "user");

        ArrayNode contentArray = objectMapper.createArrayNode();
        ObjectNode textPart = objectMapper.createObjectNode();
        textPart.put("type", "text");
        textPart.put("text", prompt);
        contentArray.add(textPart);

        ObjectNode imagePart = objectMapper.createObjectNode();
        imagePart.put("type", "image_url");
        ObjectNode imageUrl = objectMapper.createObjectNode();
        imageUrl.put("url", dataUrl);
        imagePart.set("image_url", imageUrl);
        contentArray.add(imagePart);

        userMessage.set("content", contentArray);
        messages.add(userMessage);
        requestJson.set("messages", messages);

        return requestJson.toString();
    }

    private JsonNode sendOpenRouterRequest(String requestBody) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://openrouter.ai/api/v1/chat/completions"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("OpenRouter returned non-2xx status {}: {}", response.statusCode(), response.body());
                throw new IllegalStateException("OpenRouter request failed with status " + response.statusCode() + ": " + response.body());
            }

            return objectMapper.readTree(response.body());
        } catch (Exception e) {
            log.error("OpenRouter request failed", e);
            if (isDevelopment()) {
                throw new IllegalStateException("OpenRouter request failed: " + e.getMessage(), e);
            }
            throw new IllegalStateException("OpenRouter request failed.", e);
        }
    }

    private String parseOpenRouterResponse(JsonNode root) {
        if (root == null) {
            throw new IllegalStateException("OpenRouter response was empty.");
        }

        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            log.error("OpenRouter response does not contain choices: {}", root.toPrettyString());
            throw new IllegalStateException("OpenRouter response did not contain completion choices.");
        }

        JsonNode messageNode = choices.get(0).path("message");
        if (messageNode.isMissingNode()) {
            log.error("OpenRouter response does not contain message content: {}", root.toPrettyString());
            throw new IllegalStateException("OpenRouter response missing message content.");
        }

        JsonNode contentNode = messageNode.path("content");
        if (contentNode.isTextual()) {
            return contentNode.asText().trim();
        }

        if (contentNode.isArray()) {
            List<String> parts = new ArrayList<>();
            for (JsonNode item : contentNode) {
                if (item.isTextual()) {
                    parts.add(item.asText());
                } else if (item.path("type").asText().equals("text") && item.has("text")) {
                    parts.add(item.path("text").asText());
                }
            }
            if (!parts.isEmpty()) {
                return String.join("\n", parts).trim();
            }
        }

        if (contentNode.isObject() && contentNode.has("text")) {
            return contentNode.path("text").asText().trim();
        }

        log.error("Unexpected OpenRouter content format: {}", contentNode.toPrettyString());
        throw new IllegalStateException("Could not parse OpenRouter response content.");
    }

    private boolean isDevelopment() {
        if (activeProfiles == null || activeProfiles.isBlank()) {
            return false;
        }
        return Stream.of(activeProfiles.split(","))
                .map(String::trim)
                .anyMatch(profile -> "dev".equalsIgnoreCase(profile) || "development".equalsIgnoreCase(profile));
    }

    private String generateFallbackLongDescription(String imagePath, String shortDescription, String tags) {
        String imageName = Path.of(imagePath).getFileName().toString();
        StringBuilder sb = new StringBuilder();

        sb.append("This image");
        if (imageName != null && !imageName.isBlank()) {
            sb.append(" (" + imageName + ")");
        }
        sb.append(" is described as ");

        if (shortDescription != null && !shortDescription.isBlank()) {
            sb.append(shortDescription.trim());
        } else {
            sb.append("an image without a short description");
        }

        if (tags != null && !tags.isBlank()) {
            sb.append(". Tags: ").append(tags.trim()).append(".");
        }

        sb.append(" A more detailed description can be generated when a valid OpenRouter API key is configured.");
        return sb.toString();
    }
}