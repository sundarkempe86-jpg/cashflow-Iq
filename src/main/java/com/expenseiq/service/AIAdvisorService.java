package com.expenseiq.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;

import com.expenseiq.model.Transaction;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class AIAdvisorService {

    // --- CHOOSE YOUR PROVIDER by setting the env variable AI_PROVIDER ---
    // Options: "gemini" (default, free), "groq" (free), "openai" (paid)
    private static final String PROVIDER = System.getenv().getOrDefault("AI_PROVIDER", "gemini");

    // Gemini (free) — https://aistudio.google.com/apikey
    private static final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=";
    private static final String GEMINI_KEY = System.getenv().getOrDefault("GEMINI_API_KEY", "");

    // Groq (free) — https://console.groq.com
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String GROQ_KEY = System.getenv().getOrDefault("GROQ_API_KEY", "");

    // OpenAI (paid) — https://platform.openai.com
    private static final String OPENAI_URL = "https://api.openai.com/v1/chat/completions";
    private static final String OPENAI_KEY = System.getenv().getOrDefault("OPENAI_API_KEY", "");

    private static final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    /**
     * Parses a natural-language sentence into a Transaction entity.
     * Returns null on failure — caller falls back to manual input.
     */
    public Transaction parseNaturalLanguage(String sentence, int userId) {
        String prompt = """
            Extract transaction data from this sentence and return ONLY valid JSON with these exact keys:
            amount (number), type (CREDIT or DEBIT), category (one of: Food,Transport,Shopping,\
            Health,Entertainment,Salary,Freelance,Other),
            description (string), transactionDate (YYYY-MM-DD).
            Today's date is %s. If date is relative like 'yesterday' compute it correctly.
            Return ONLY the JSON object, no markdown, no explanation.
            Sentence: "%s"
            """.formatted(LocalDate.now(), sentence);
        try {
            String content = callLLM(prompt);
            content = content.replaceAll("(?s)```json|```", "").trim();
            JsonNode data = mapper.readTree(content);

            Transaction t = new Transaction();
            t.setUserId(userId);
            t.setAmount(new BigDecimal(data.path("amount").asText("0")));
            t.setType(data.path("type").asText("DEBIT").toUpperCase());
            t.setCategory(data.path("category").asText("Other"));
            t.setDescription(data.path("description").asText(sentence));
            String dateStr = data.path("transactionDate").asText(LocalDate.now().toString());
            t.setTransactionDate(LocalDate.parse(dateStr));
            return t;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Returns markdown-formatted financial advisory bullets.
     */
    public String getFinancialAdvisory(Map<String, Double> categoryPercentages, double netBalance) {
        String dataStr = categoryPercentages.entrySet().stream()
            .map(e -> e.getKey() + ": " + String.format("%.1f%%", e.getValue()))
            .reduce((a, b) -> a + ", " + b).orElse("no data");

        String prompt = """
            You are a concise financial advisor. Given this monthly spending breakdown: %s
            and a net balance of $%.2f, provide exactly 3 short actionable bullet-point
            recommendations in markdown format (use • bullets).
            Be specific with numbers. Keep each point under 25 words. No intro text.
            """.formatted(dataStr, netBalance);
        try {
            return callLLM(prompt);
        } catch (Exception e) {
            return "• Could not load advisory. Check your AI API key environment variable.";
        }
    }

    // ── Provider router ──────────────────────────────────────────────────────

    private String callLLM(String prompt) throws IOException, InterruptedException {
        return switch (PROVIDER) {
            case "groq"   -> callOpenAIStyle(GROQ_URL,   GROQ_KEY,   "llama3-8b-8192", prompt);
            case "openai" -> callOpenAIStyle(OPENAI_URL, OPENAI_KEY, "gpt-4o-mini",    prompt);
            default       -> callGemini(prompt);
        };
    }

    // ── Gemini ───────────────────────────────────────────────────────────────

    private String callGemini(String prompt) throws IOException, InterruptedException {
        // Use Jackson to safely serialize the prompt — avoids manual escaping bugs
        String body = mapper.writeValueAsString(
            Map.of("contents", new Object[]{
                Map.of("parts", new Object[]{ Map.of("text", prompt) })
            })
        );

        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(GEMINI_URL + GEMINI_KEY))
            .header("Content-Type", "application/json")
            .timeout(Duration.ofSeconds(20))
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) throw new IOException("Gemini error " + res.statusCode() + ": " + res.body());

        JsonNode root = mapper.readTree(res.body());
        return root.path("candidates").get(0)
                   .path("content").path("parts").get(0)
                   .path("text").asText();
    }

    // ── OpenAI-compatible (OpenAI + Groq share the same request format) ──────

    private String callOpenAIStyle(String url, String key, String model, String prompt)
        throws IOException, InterruptedException {

        String body = mapper.writeValueAsString(Map.of(
            "model", model,
            "messages", new Object[]{ Map.of("role", "user", "content", prompt) },
            "temperature", 0.3,
            "max_tokens", 400
        ));

        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + key)
            .timeout(Duration.ofSeconds(20))
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) throw new IOException("API error " + res.statusCode() + ": " + res.body());

        JsonNode root = mapper.readTree(res.body());
        return root.path("choices").get(0).path("message").path("content").asText();
    }
}
