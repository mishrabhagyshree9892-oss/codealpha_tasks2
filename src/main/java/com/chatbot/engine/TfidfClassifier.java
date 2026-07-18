package com.chatbot.engine;

import com.chatbot.nlp.NLPProcessor;

import java.util.*;

public class TfidfClassifier {
    private List<IntentQuestionPair> trainingPairs = new ArrayList<>();
    private Set<String> vocabulary = new HashSet<>();
    private Map<String, Integer> documentFrequency = new HashMap<>();
    private int totalDocuments = 0;
    private Map<IntentQuestionPair, Map<String, Double>> normalizedDocVectors = new HashMap<>();

    public static class IntentQuestionPair {
        public final Intent intent;
        public final String originalQuestion;
        public final List<String> stemmedTokens;

        public IntentQuestionPair(Intent intent, String originalQuestion, List<String> stemmedTokens) {
            this.intent = intent;
            this.originalQuestion = originalQuestion;
            this.stemmedTokens = stemmedTokens;
        }
    }

    public static class MatchResult {
        public final Intent intent;
        public final String matchedQuestion;
        public final double similarityScore;

        public MatchResult(Intent intent, String matchedQuestion, double similarityScore) {
            this.intent = intent;
            this.matchedQuestion = matchedQuestion;
            this.similarityScore = similarityScore;
        }
    }

    public synchronized void train(List<Intent> intents) {
        trainingPairs.clear();
        vocabulary.clear();
        documentFrequency.clear();
        normalizedDocVectors.clear();
        
        List<IntentQuestionPair> pairs = new ArrayList<>();
        for (Intent intent : intents) {
            for (String q : intent.getQuestions()) {
                List<String> tokens = NLPProcessor.preprocess(q);
                if (!tokens.isEmpty()) {
                    pairs.add(new IntentQuestionPair(intent, q, tokens));
                }
            }
        }
        
        this.trainingPairs = pairs;
        this.totalDocuments = pairs.size();

        // 1. Build Vocabulary and Document Frequency
        for (IntentQuestionPair pair : pairs) {
            Set<String> uniqueTermsInDoc = new HashSet<>(pair.stemmedTokens);
            for (String term : uniqueTermsInDoc) {
                vocabulary.add(term);
                documentFrequency.put(term, documentFrequency.getOrDefault(term, 0) + 1);
            }
        }

        // 2. Compute TF-IDF vector for each training question and normalize it
        for (IntentQuestionPair pair : pairs) {
            Map<String, Double> rawWeights = new HashMap<>();
            double sumSquares = 0.0;

            Map<String, Integer> termCounts = getTermCounts(pair.stemmedTokens);
            for (Map.Entry<String, Integer> entry : termCounts.entrySet()) {
                String term = entry.getKey();
                double tf = entry.getValue();
                double idf = computeIdf(term);
                double tfidf = tf * idf;
                rawWeights.put(term, tfidf);
                sumSquares += tfidf * tfidf;
            }

            double magnitude = Math.sqrt(sumSquares);
            Map<String, Double> normWeights = new HashMap<>();
            if (magnitude > 0) {
                for (Map.Entry<String, Double> entry : rawWeights.entrySet()) {
                    normWeights.put(entry.getKey(), entry.getValue() / magnitude);
                }
            }
            normalizedDocVectors.put(pair, normWeights);
        }
    }

    private double computeIdf(String term) {
        int df = documentFrequency.getOrDefault(term, 0);
        if (df == 0) return 0.0;
        return Math.log(1.0 + ((double) totalDocuments / df));
    }

    private Map<String, Integer> getTermCounts(List<String> tokens) {
        Map<String, Integer> counts = new HashMap<>();
        for (String t : tokens) {
            counts.put(t, counts.getOrDefault(t, 0) + 1);
        }
        return counts;
    }

    public synchronized MatchResult classify(String userQuery) {
        List<String> queryTokens = NLPProcessor.preprocess(userQuery);
        if (queryTokens.isEmpty() || trainingPairs.isEmpty()) {
            return null;
        }

        // 1. Build TF-IDF vector for query
        Map<String, Integer> queryTermCounts = getTermCounts(queryTokens);
        Map<String, Double> rawQueryWeights = new HashMap<>();
        double sumSquares = 0.0;

        for (Map.Entry<String, Integer> entry : queryTermCounts.entrySet()) {
            String term = entry.getKey();
            double tf = entry.getValue();
            double idf = computeIdf(term);
            double tfidf = tf * idf;
            rawQueryWeights.put(term, tfidf);
            sumSquares += tfidf * tfidf;
        }

        double queryMagnitude = Math.sqrt(sumSquares);
        if (queryMagnitude == 0) {
            return null;
        }

        // Normalize query vector
        Map<String, Double> normalizedQueryVector = new HashMap<>();
        for (Map.Entry<String, Double> entry : rawQueryWeights.entrySet()) {
            normalizedQueryVector.put(entry.getKey(), entry.getValue() / queryMagnitude);
        }

        // 2. Compute Cosine Similarity against all training questions
        IntentQuestionPair bestPair = null;
        double bestSimilarity = -1.0;

        for (IntentQuestionPair pair : trainingPairs) {
            Map<String, Double> docVector = normalizedDocVectors.get(pair);
            if (docVector == null) continue;

            double similarity = 0.0;
            for (String term : normalizedQueryVector.keySet()) {
                if (docVector.containsKey(term)) {
                    similarity += normalizedQueryVector.get(term) * docVector.get(term);
                }
            }

            if (similarity > bestSimilarity) {
                bestSimilarity = similarity;
                bestPair = pair;
            }
        }

        if (bestPair != null) {
            return new MatchResult(bestPair.intent, bestPair.originalQuestion, bestSimilarity);
        }

        return null;
    }
}
