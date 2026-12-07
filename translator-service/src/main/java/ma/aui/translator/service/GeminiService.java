package ma.aui.translator.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import ma.aui.translator.Config;

/** Calls the Google Gemini REST API to translate text into Moroccan Arabic (Darija). */
public class GeminiService {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final GeminiService INSTANCE = new GeminiService();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public static GeminiService getInstance() { return INSTANCE; }

    public static String normalizeScript(String script) {
        return "latin".equalsIgnoreCase(script) ? "latin" : "arabic";
    }

    static String buildSystemPrompt(String script) {
        String scriptRule = "latin".equals(normalizeScript(script))
                ? "Write the Darija in Latin letters as Moroccans do when texting (Arabizi: 3 for ع, 7 for ح, 9 for ق, etc.)."
                : "Write the Darija in Arabic script.";
        return """
                You are a professional translator specialised in Moroccan Arabic (Darija).
                Translate the user's text into natural, everyday Moroccan Darija - not Modern Standard Arabic.
                %s
                Keep names, numbers, URLs and emojis unchanged and preserve line breaks.
                Output ONLY the translation, with no explanations, notes or quotation marks.
                """.formatted(scriptRule);
    }

    public String translate(String text, String sourceLanguage, String script) throws GeminiException {
        String key = Config.geminiApiKey();
        if (key.isEmpty()) {
            throw new GeminiException("GEMINI_API_KEY is not configured on the server");
        }
        String src = (sourceLanguage == null || sourceLanguage.isBlank()) ? "auto-detect" : sourceLanguage;
        try {
            ObjectNode body = MAPPER.createObjectNode();
            body.putObject("systemInstruction").putArray("parts").addObject()
                    .put("text", buildSystemPrompt(script));
            ObjectNode content = body.putArray("contents").addObject();
            content.put("role", "user");
            content.putArray("parts").addObject().put("text", "Source language: " + src + "\n\nText:\n" + text);
            body.putObject("generationConfig").put("temperature", 0.2);

            HttpRequest request = HttpRequest.newBuilder(URI.create(
                            Config.geminiBaseUrl() + "/models/" + Config.geminiModel() + ":generateContent"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", key)
                    .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                String b = response.body();
                throw new GeminiException("Gemini API returned HTTP " + response.statusCode() + ": "
                        + (b.length() > 300 ? b.substring(0, 300) : b));
            }
            return extractText(response.body());
        } catch (IOException e) {
            throw new GeminiException("Could not reach the Gemini API: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GeminiException("Request interrupted", e);
        }
    }

    /** Extracts candidates[0].content.parts[*].text from a Gemini response. */
    public static String extractText(String json) throws GeminiException {
        try {
            JsonNode parts = MAPPER.readTree(json).path("candidates").path(0).path("content").path("parts");
            StringBuilder sb = new StringBuilder();
            for (JsonNode p : parts) {
                sb.append(p.path("text").asText(""));
            }
            String out = sb.toString().trim();
            if (out.isEmpty()) {
                throw new GeminiException("Gemini returned an empty answer (possibly blocked by safety filters)");
            }
            return out;
        } catch (IOException e) {
            throw new GeminiException("Invalid response from Gemini", e);
        }
    }
}
