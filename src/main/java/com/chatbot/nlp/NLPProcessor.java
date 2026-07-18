package com.chatbot.nlp;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NLPProcessor {
    private static final Set<String> STOP_WORDS = new HashSet<>();

    static {
        // Core English stop words
        String[] words = {
            "a", "about", "above", "after", "again", "against", "all", "am", "an", "and", 
            "any", "are", "aren't", "as", "at", "be", "because", "been", "before", "being", 
            "below", "between", "both", "but", "by", "can't", "cannot", "could", "couldn't", 
            "did", "didn't", "do", "does", "doesn't", "doing", "don't", "down", "during", 
            "each", "few", "for", "from", "further", "had", "hadn't", "has", "hasn't", "have", 
            "haven't", "having", "he", "he'd", "he'll", "he's", "her", "here", "here's", "hers", 
            "herself", "him", "himself", "his", "how's", "i", "i'd", "i'll", "i'm", "i've", 
            "if", "in", "into", "is", "isn't", "it", "it's", "its", "itself", "let's", "me", 
            "more", "most", "mustn't", "my", "myself", "no", "nor", "not", "of", "off", "on", 
            "once", "only", "or", "other", "ought", "our", "ours", "ourselves", "out", "over", 
            "own", "same", "shan't", "she", "she'd", "she'll", "she's", "should", "shouldn't", 
            "so", "some", "such", "than", "that", "that's", "the", "their", "theirs", "them", 
            "themselves", "then", "there", "there's", "these", "they", "they'd", "they'll", 
            "they're", "they've", "this", "those", "through", "to", "too", "under", "until", 
            "up", "very", "was", "wasn't", "we", "we'd", "we'll", "we're", "we've", "were", 
            "weren't", "what's", "when's", "where's", "which", "while", "who's", "whom", 
            "why's", "with", "won't", "would", "wouldn't", "you", "you'd", "you'll", "you're", 
            "you've", "your", "yours", "yourself", "yourselves"
        };
        for (String w : words) {
            STOP_WORDS.add(w.trim().toLowerCase());
        }
    }

    /**
     * Preprocesses a text string: tokenizes, cleans, removes stop words, and stems.
     * @param text The raw input text.
     * @return A list of cleaned and stemmed tokens.
     */
    public static List<String> preprocess(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return tokens;
        }

        // Lowercase and replace non-alphanumeric characters with spaces
        String cleaned = text.toLowerCase()
                             .replaceAll("[^a-zA-Z0-9\\s]", " ")
                             .replaceAll("\\s+", " ");

        String[] rawTokens = cleaned.split("\\s+");
        for (String token : rawTokens) {
            token = token.trim();
            if (token.isEmpty()) continue;
            
            // Skip stop words
            if (STOP_WORDS.contains(token)) {
                continue;
            }

            // Stem the word
            String stemmed = Stemmer.stemWord(token);
            if (stemmed != null && !stemmed.isEmpty()) {
                tokens.add(stemmed);
            }
        }
        return tokens;
    }
}
