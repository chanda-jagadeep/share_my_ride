package com.example.sharemyride;

public class Offer {
    private String title;
    private String description;
    private int imageResId;

    public Offer(String title, String description, int imageResId) {
        this.title = title;
        this.description = description;
        this.imageResId = imageResId;
    }

    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getImageResId() { return imageResId; }
}