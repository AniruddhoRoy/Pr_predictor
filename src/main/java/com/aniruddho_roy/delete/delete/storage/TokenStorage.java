package com.aniruddho_roy.delete.delete.storage;

import java.util.prefs.Preferences;

public class TokenStorage {

    private static final Preferences prefs =
            Preferences.userNodeForPackage(TokenStorage.class);

    private static final String TOKEN_KEY = "refresh_token";

    public static void saveToken(String token) {
        prefs.put(TOKEN_KEY, token);
    }

    public static String getToken() {
        return prefs.get(TOKEN_KEY, null);
    }

    public static void removeToken() {
        prefs.remove(TOKEN_KEY);
    }

    public static boolean hasToken() {
            return getToken() != null;
    }
}