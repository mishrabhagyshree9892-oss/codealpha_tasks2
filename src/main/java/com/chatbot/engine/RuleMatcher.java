package com.chatbot.engine;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

public class RuleMatcher {

    public static class RuleMatch {
        public final String ruleName;
        public final String response;

        public RuleMatch(String ruleName, String response) {
            this.ruleName = ruleName;
            this.response = response;
        }
    }

    public static RuleMatch match(String message) {
        if (message == null) return null;
        String clean = message.toLowerCase().trim().replaceAll("[^a-zA-Z0-9\\s]", "");

        // 1. Greetings
        if (matchesPattern(clean, "^(hi|hello|hey|greetings|good\\s*morning|good\\s*afternoon|yo)$") || 
            matchesPattern(clean, ".*(hello|greetings|hey\\s*there).*")) {
            return new RuleMatch("Greeting Rule", "Hello there! How can I assist you today?");
        }

        // 2. Farewells
        if (matchesPattern(clean, "^(bye|goodbye|see\\s*you|farewell|exit)$") || 
            matchesPattern(clean, ".*(goodbye|see\\s*you\\s*later).*")) {
            return new RuleMatch("Farewell Rule", "Goodbye! Have a wonderful day!");
        }

        // 3. Identity
        if (matchesPattern(clean, ".*who\\s*are\\s*you.*") || 
            matchesPattern(clean, ".*what\\s*is\\s*your\\s*name.*") || 
            matchesPattern(clean, ".*tell\\s*me\\s*your\\s*name.*")) {
            return new RuleMatch("Identity Rule", "I am the AI Chatbot, your interactive virtual assistant powered by Java and NLP!");
        }

        // 4. Time
        if (matchesPattern(clean, ".*what\\s*time\\s*is\\s*it.*") || 
            matchesPattern(clean, ".*current\\s*time.*") || 
            matchesPattern(clean, ".*tell\\s*me\\s*the\\s*time.*") ||
            matchesPattern(clean, ".*whats\\s*the\\s*time.*")) {
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh:mm a");
            return new RuleMatch("Time Rule", "The current time is " + now.format(formatter) + ".");
        }

        // 5. Date
        if (matchesPattern(clean, ".*what\\s*date\\s*is\\s*it.*") || 
            matchesPattern(clean, ".*todays\\s*date.*") || 
            matchesPattern(clean, ".*what\\s*is\\s*the\\s*date.*") || 
            matchesPattern(clean, ".*what\\s*day\\s*is\\s*it.*")) {
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy");
            return new RuleMatch("Date Rule", "Today's date is " + now.format(formatter) + ".");
        }

        // 6. Help/Commands
        if (matchesPattern(clean, "^(help|commands|what\\s*can\\s*you\\s*do)$") || 
            matchesPattern(clean, ".*(show\\s*help|how\\s*to\\s*use).*")) {
            return new RuleMatch("Help Rule", "I can help you with FAQs, tell you the time/date, or answer rule-based prompts. Try asking about our company, location, or business hours!");
        }

        return null;
    }

    private static boolean matchesPattern(String text, String regex) {
        return Pattern.compile(regex).matcher(text).matches();
    }
}
