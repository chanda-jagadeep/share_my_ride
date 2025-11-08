package com.example.sharemyride;

public class FaqItem {
    String question;
    String answer;
    boolean isExpanded;

    public FaqItem(String question, String answer) {
        this.question = question;
        this.answer = answer;
        this.isExpanded = false;
    }
}