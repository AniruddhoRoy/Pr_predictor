package com.aniruddho_roy.delete.delete.additional;

import java.util.Map;
import static java.util.Map.entry;

public final class Constants {
    public static final String APPLICATION_NAME = "PR Workspace";
    public static final String API_SERVER_URL = "http://127.0.0.1:8001";
//    public static final String API_SERVER_URL = "https://project-backend-vopy.onrender.com";
    public static final String DEFAULT_DATABASE_HOST = "";
    public static final int DEFAULT_DATABASE_PORT = 3306;

    public static final int APPLICATION_WIDTH = 1220;
    public static final int APPLICATION_HEIGHT = 820;
    public static final int SIDEBAR_WIDTH = 224;
    public static final int LOGIN_FORM_WIDTH = 400;
    public static final int AUTH_CARD_WIDTH = 1080;
    public static final int AUTH_CARD_HEIGHT = 680;
    public static final int AUTH_STORY_WIDTH = 440;
    public static final int MESSAGE_BUBBLE_MAX_WIDTH = 430;
    public static final String LIGHT_STYLESHEET = "/css/light.css";

    public static final int SHARED_MODEL_CREDIT_COST = 3;
    public static final int PAGE_SIZE = 50;
    public static final int CONNECT_TIMEOUT_SECONDS = 10;
    public static final int REQUEST_TIMEOUT_SECONDS = 120;

    // Change this palette, rebuild, and restart the client.
    public static final Map<String, String> COLORS = Map.ofEntries(
            entry("background", "#F5F7FC"),
            entry("surface", "#FFFFFF"),
            entry("surface-alt", "#F8FAFD"),
            entry("text", "#19243B"),
            entry("muted", "#6F7C92"),
            entry("border", "#E3E8F1"),
            entry("input-border", "#D2DAE7"),
            entry("primary", "#4F46E5"),
            entry("primary-hover", "#4338CA"),
            entry("primary-soft", "#EEF0FF"),
            entry("on-primary", "#FFFFFF"),
            entry("success", "#147D59"),
            entry("success-soft", "#EAF7F0"),
            entry("warning", "#945B07"),
            entry("warning-soft", "#FFF5DD"),
            entry("error", "#B42332"),
            entry("error-soft", "#FFF0F1"),
            entry("auth-wash", "#F4F6FF"),
            entry("auth-shadow", "rgba(30, 41, 70, 0.10)"),
            entry("dropdown-shadow", "rgba(25, 36, 59, 0.14)"),
            entry("transparent", "transparent")
    );

    private Constants() {}
}
