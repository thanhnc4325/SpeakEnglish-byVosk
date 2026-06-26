package com.speakup.models;

public class SpeakingTopic {
    public int id;
    public String name;
    public String description;
    public String level;
    public String image_url;
    public boolean locked = false;
    public String content_json; // Lưu chuỗi JSON các câu thoại
}