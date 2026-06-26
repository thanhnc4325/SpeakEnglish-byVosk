package com.speakup.models;

public class User {
    public int id;
    public String username;
    public String password;
    public String name;
    public String frame = "default";
    public String role = "user";
    public String language = "en";

    // Phân tách XP và Level như bản cũ
    public int current_xp = 0;
    public int current_level = 1;

    // Tiến độ Roadmap
    public int unlocked_lesson = 1;
}
