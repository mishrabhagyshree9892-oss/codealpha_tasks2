package com.chatbot.engine;

import com.chatbot.nlp.NLPProcessor;

import java.util.List;

public class ChatbotEngine {
    private final FAQDatabase database;
    private final TfidfClassifier classifier;
    private static final double CONFIDENCE_THRESHOLD = 0.15;

    public static class ChatResponse {
        public String answer;
        public String matchType;      // "rule", "ml", "fallback"
        public String matchedQuestion;
        public double confidence;
        public String category;
        public List<String> processedTokens;

        public ChatResponse(String answer, String matchType, String matchedQuestion,
                            double confidence, String category, List<String> processedTokens) {
            this.answer = answer;
            this.matchType = matchType;
            this.matchedQuestion = matchedQuestion;
            this.confidence = confidence;
            this.category = category;
            this.processedTokens = processedTokens;
        }
    }

    public ChatbotEngine(FAQDatabase database) {
        this.database = database;
        this.classifier = new TfidfClassifier();
        retrain();
    }

    public void retrain() {
        List<Intent> intents = database.getIntents();
        classifier.train(intents);
        System.out.println("[ChatbotEngine] Retrained on " + intents.size() + " intents.");
    }

    public ChatResponse respond(String userMessage) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return new ChatResponse(
                "Please type a message so I can help you!",
                "fallback", null, 0.0, null,
                List.of()
            );
        }

        // Step 1: Try Rule Matcher first (fast, deterministic)
        RuleMatcher.RuleMatch ruleMatch = RuleMatcher.match(userMessage);
        if (ruleMatch != null) {
            return new ChatResponse(
                ruleMatch.response,
                "rule",
                ruleMatch.ruleName,
                1.0,
                "conversational",
                NLPProcessor.preprocess(userMessage)
            );
        }

        // Step 2: ML Classification (TF-IDF Cosine Similarity)
        TfidfClassifier.MatchResult mlResult = classifier.classify(userMessage);
        if (mlResult != null && mlResult.similarityScore >= CONFIDENCE_THRESHOLD) {
            return new ChatResponse(
                mlResult.intent.getAnswer(),
                "ml",
                mlResult.matchedQuestion,
                mlResult.similarityScore,
                mlResult.intent.getCategory(),
                NLPProcessor.preprocess(userMessage)
            );
        }

        // Step 3: Fallback
        String fallbackMsg = "I'm not sure I understand that. Could you rephrase? " +
            "Try asking about our company, contact info, hours, or location. " +
            "You can also type 'help' to see what I can do!";
        return new ChatResponse(
            fallbackMsg,
            "fallback",
            null,
            mlResult != null ? mlResult.similarityScore : 0.0,
            null,
            NLPProcessor.preprocess(userMessage)
        );
    }
}
