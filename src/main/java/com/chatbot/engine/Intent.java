package com.chatbot.engine;

import java.util.ArrayList;
import java.util.List;

public class Intent {
    private String id;
    private String category;
    private List<String> questions = new ArrayList<>();
    private String answer;

    public Intent() {
    }

    public Intent(String id, String category, List<String> questions, String answer) {
        this.id = id;
        this.category = category;
        this.questions = questions;
        this.answer = answer;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public List<String> getQuestions() {
        return questions;
    }

    public void setQuestions(List<String> questions) {
        this.questions = questions;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }
}
