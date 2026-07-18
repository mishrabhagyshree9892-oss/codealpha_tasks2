package com.chatbot.engine;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class FAQDatabase {
    private static final String FILE_NAME = "faq.json";
    private final ObjectMapper mapper;
    private List<Intent> intents;
    private final File dataFile;

    public FAQDatabase() {
        this.mapper = new ObjectMapper();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.dataFile = new File(FILE_NAME);
        this.intents = new ArrayList<>();
        loadDatabase();
    }

    private void loadDatabase() {
        try {
            // Check if faq.json exists in workspace root
            if (!dataFile.exists()) {
                // Try loading seed file from classpath resources
                try (InputStream is = getClass().getClassLoader().getResourceAsStream(FILE_NAME)) {
                    if (is != null) {
                        Files.copy(is, dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    } else {
                        // If classpath resource doesn't exist, create an empty seed structure
                        writeInitialSeed();
                    }
                }
            }

            // Read from the local file
            if (dataFile.exists()) {
                intents = mapper.readValue(dataFile, new TypeReference<List<Intent>>() {});
            }
        } catch (IOException e) {
            System.err.println("Error loading FAQ Database: " + e.getMessage());
            e.printStackTrace();
            intents = new ArrayList<>();
        }
    }

    private void writeInitialSeed() throws IOException {
        List<Intent> seedList = new ArrayList<>();
        
        List<String> q1 = new ArrayList<>();
        q1.add("What is your company name?");
        q1.add("Who made you?");
        q1.add("What company owns this chatbot?");
        seedList.add(new Intent("1", "company", q1, "We are AI Corp, dedicated to making premium AI chatbots!"));

        List<String> q2 = new ArrayList<>();
        q2.add("What are your business hours?");
        q2.add("When are you open?");
        q2.add("What is your schedule?");
        seedList.add(new Intent("2", "hours", q2, "Our business hours are Monday through Friday, 9:00 AM to 6:00 PM."));

        List<String> q3 = new ArrayList<>();
        q3.add("How can I contact support?");
        q3.add("What is your email?");
        q3.add("Give me your phone number.");
        seedList.add(new Intent("3", "contact", q3, "You can contact support via email at support@ai.com or call us at +1-800-555-0199."));

        List<String> q4 = new ArrayList<>();
        q4.add("Where is your office located?");
        q4.add("What is your address?");
        q4.add("Where are you based?");
        seedList.add(new Intent("4", "location", q4, "Our headquarters is located at 123 Glassmorphism Blvd, Suite 400, Silicon Valley, CA."));

        mapper.writeValue(dataFile, seedList);
    }

    public synchronized List<Intent> getIntents() {
        return new ArrayList<>(intents);
    }

    public synchronized void saveIntents(List<Intent> newIntents) {
        this.intents = new ArrayList<>(newIntents);
        try {
            mapper.writeValue(dataFile, this.intents);
        } catch (IOException e) {
            System.err.println("Error saving FAQ Database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public synchronized void addIntent(Intent intent) {
        boolean updated = false;
        for (int i = 0; i < intents.size(); i++) {
            if (intents.get(i).getId().equals(intent.getId())) {
                intents.set(i, intent);
                updated = true;
                break;
            }
        }
        if (!updated) {
            intents.add(intent);
        }
        saveIntents(intents);
    }

    public synchronized void deleteIntent(String id) {
        intents.removeIf(intent -> intent.getId().equals(id));
        saveIntents(intents);
    }
}
