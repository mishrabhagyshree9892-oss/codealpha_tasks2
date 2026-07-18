package com.chatbot;

import com.chatbot.engine.ChatbotEngine;
import com.chatbot.engine.FAQDatabase;
import com.chatbot.engine.Intent;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

import java.util.*;

public class App {
    static final ObjectMapper mapper = new ObjectMapper();

    public static void main(String[] args) {
        FAQDatabase database = new FAQDatabase();
        ChatbotEngine engine = new ChatbotEngine(database);

        Javalin app = Javalin.create(config -> {
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = "/web";
                staticFiles.location = Location.CLASSPATH;
            });
            config.bundledPlugins.enableCors(cors -> cors.addRule(rule -> {
                rule.anyHost();
            }));
        }).start(8080);

        // ── GET /api/chat ─────────────────────────────────────────────────────────
        app.get("/api/chat", ctx -> {
            String message = ctx.queryParam("message");
            ChatbotEngine.ChatResponse resp = engine.respond(message);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("answer",          resp.answer);
            result.put("matchType",        resp.matchType);
            result.put("matchedQuestion",  resp.matchedQuestion);
            result.put("confidence",       Math.round(resp.confidence * 1000.0) / 1000.0);
            result.put("category",         resp.category);
            result.put("processedTokens",  resp.processedTokens);
            ctx.json(result);
        });

        // ── GET /api/intents ──────────────────────────────────────────────────────
        app.get("/api/intents", ctx -> {
            ctx.json(database.getIntents());
        });

        // ── POST /api/train ───────────────────────────────────────────────────────
        app.post("/api/train", ctx -> {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = mapper.readValue(ctx.body(), Map.class);
                String id          = String.valueOf(body.getOrDefault("id", UUID.randomUUID().toString()));
                String category    = String.valueOf(body.getOrDefault("category", "custom"));
                String answer      = String.valueOf(body.get("answer"));
                @SuppressWarnings("unchecked")
                List<String> questions = (List<String>) body.get("questions");

                if (questions == null || questions.isEmpty() || answer == null || answer.isEmpty()) {
                    ctx.status(400).json(Map.of("error", "questions and answer are required."));
                    return;
                }

                Intent intent = new Intent(id, category, questions, answer);
                database.addIntent(intent);
                engine.retrain();
                ctx.json(Map.of("success", true, "message", "Intent saved and bot retrained!"));
            } catch (Exception e) {
                ctx.status(500).json(Map.of("error", e.getMessage()));
            }
        });

        // ── DELETE /api/intents/:id ───────────────────────────────────────────────
        app.delete("/api/intents/{id}", ctx -> {
            String id = ctx.pathParam("id");
            database.deleteIntent(id);
            engine.retrain();
            ctx.json(Map.of("success", true, "message", "Intent deleted and bot retrained."));
        });

        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║  AI NLP Chatbot — RUNNING            ║");
        System.out.println("║  http://localhost:8080               ║");
        System.out.println("╚══════════════════════════════════════╝");
    }
}
