
package edu.college.skillshare.service;

import com.google.gson.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

public final class LearningAssistant {

   
private static final String MODEL =
        System.getenv().getOrDefault("GEMINI_MODEL", "gemini-3.5-flash-lite");
 

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    private static final Gson GSON = new Gson();

    private LearningAssistant() {}

    public static Map<String, Object> answer(String question) {

        String q = question == null ? "" : question.trim();

        if (q.isBlank())
            throw new IllegalArgumentException("Please enter a question.");

        if (q.length() > 500)
            throw new IllegalArgumentException("Please keep your question under 500 characters.");

        String prompt =
                "You are SkillBridge Assistant, a helpful tutor for college students. " +
                "Answer in clear, beginner-friendly language. " +
                "Explain concepts step by step when useful. " +
                "Include a small example for programming questions. " +
                "Support programming, computer science, databases, projects, study skills and placements. " +
                "Use short paragraphs and numbered steps when helpful.\n\n" +
                "Student question: " + q;

        return Map.of("answer", generateText(prompt, false), "type", "gemini");
    }

    public static Map<String, Object> roadmap(String skill, String level, String pace) {

        String name = skill == null ? "" : skill.trim();

        if (name.length() < 2 || name.length() > 60)
            throw new IllegalArgumentException(
                    "Enter the skill you are currently learning (2-60 characters).");

        String prompt =
                "Create a useful, ordered learning roadmap for the skill the student is CURRENTLY LEARNING: \"" +
                name + "\". " +
                "Assume the student is a beginner. " +
                "Start with foundations and progress to practical, advanced use. " +
                "Include skill-specific topics in prerequisite order, hands-on practice for every step, " +
                "and a final realistic mini-project. " +
                "Return ONLY valid JSON, no markdown fences, in exactly this shape: " +
                "{\"skill\":string,\"durationDays\":integer,\"steps\":[{\"step\":integer,\"topic\":string,\"suggestedDays\":integer,\"practice\":string}],\"note\":string}. " +
                "Use 6 to 10 steps. suggestedDays should add up approximately to durationDays. " +
                "Keep the roadmap specific to " + name + ".";

        String raw = generateText(prompt, true).trim();

        raw = raw.replaceAll("(?s)^```(?:json)?\\s*", "")
                 .replaceAll("\\s*```$", "")
                 .trim();

        try {

            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();

            String returnedSkill = getString(obj, "skill", name);

            int duration = obj.has("durationDays")
                    ? obj.get("durationDays").getAsInt() : 28;

            JsonArray arr = obj.getAsJsonArray("steps");

            if (arr == null || arr.size() == 0)
                throw new IllegalStateException("Gemini returned an empty roadmap.");

            List<Map<String, Object>> steps = new ArrayList<>();

            int index = 1;

            for (JsonElement element : arr) {

                JsonObject s = element.getAsJsonObject();

                steps.add(Map.of(
                        "step", s.has("step") ? s.get("step").getAsInt() : index,
                        "topic", getString(s, "topic", "Study the next core topic"),
                        "suggestedDays", s.has("suggestedDays")
                                ? s.get("suggestedDays").getAsInt() : 3,
                        "practice", getString(s, "practice",
                                "Practise this topic with a small exercise.")
                ));

                index++;
            }

            return Map.of(
                    "skill", returnedSkill,
                    "level", "Beginner-friendly",
                    "pace", "Personalized",
                    "durationDays", duration,
                    "steps", steps,
                    "note", getString(obj, "note",
                            "Adjust the suggested schedule to your available study time.")
            );

        } catch (RuntimeException ex) {

            throw new IllegalStateException(
                    "Gemini could not format the roadmap. Please try again.");
        }
    }

    private static String getString(JsonObject obj, String key, String fallback) {

        return obj.has(key) && !obj.get(key).isJsonNull()
                ? obj.get(key).getAsString() : fallback;
    }

    private static String generateText(String prompt, boolean jsonMode) {

        String key = System.getenv("GEMINI_API_KEY");

        if (key == null || key.isBlank())
            throw new IllegalStateException(
                    "Gemini is not configured. Add GEMINI_API_KEY to Render environment variables and redeploy.");

        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);

        JsonArray parts = new JsonArray();
        parts.add(part);

        JsonObject content = new JsonObject();
        content.add("parts", parts);

        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject requestBody = new JsonObject();
        requestBody.add("contents", contents);

        JsonObject config = new JsonObject();
        config.addProperty("temperature", 0.5);
        config.addProperty("maxOutputTokens", jsonMode ? 3500 : 1800);

        if (jsonMode)
            config.addProperty("responseMimeType", "application/json");

        requestBody.add("generationConfig", config);

        String endpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/" +
                MODEL + ":generateContent";

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(70))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", key)
                .POST(HttpRequest.BodyPublishers.ofString(
                        GSON.toJson(requestBody)))
                .build();

        try {

            HttpResponse<String> response =
                    CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

            JsonObject responseJson =
                    JsonParser.parseString(response.body()).getAsJsonObject();

            if (response.statusCode() < 200 || response.statusCode() >= 300) {

                String detail = responseJson.has("error")
                        ? responseJson.getAsJsonObject("error")
                                .get("message").getAsString()
                        : "Gemini API request failed.";

                throw new IllegalStateException("Gemini API error: " + detail);
            }

            JsonArray candidates = responseJson.getAsJsonArray("candidates");

            if (candidates == null || candidates.isEmpty())
                throw new IllegalStateException(
                        "Gemini did not return an answer. Please try again.");

            JsonArray outputParts = candidates.get(0)
                    .getAsJsonObject()
                    .getAsJsonObject("content")
                    .getAsJsonArray("parts");

            StringBuilder text = new StringBuilder();

            for (JsonElement p : outputParts) {

                if (p.getAsJsonObject().has("text")) {
                    text.append(
                            p.getAsJsonObject().get("text").getAsString());
                }
            }

            if (text.toString().isBlank())
                throw new IllegalStateException(
                        "Gemini returned an empty answer. Please try again.");

            return text.toString().trim();

        } catch (java.net.http.HttpTimeoutException e) {

            throw new IllegalStateException(
                    "Gemini took too long to respond. Please try again.");

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "The AI request was interrupted. Please try again.");

        } catch (java.io.IOException | JsonParseException e) {

            throw new IllegalStateException(
                    "Could not connect to Gemini. Please try again in a moment.");
        }
    }
}
