package com.aniruddho_roy.delete.delete.api;

import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

public class AuthApi {
    public void register(String fullName, String email, String password) throws Exception {
        ApiRequest.postPublic("/auth/register", Map.of("full_name", fullName, "email", email, "password", password));
    }

    public void login(String email, String password) throws Exception {
        JsonNode token = ApiRequest.postPublic("/auth/login", Map.of("email", email, "password", password)).path("access_token");
        if (!token.isTextual() || token.asText().isBlank()) {
            throw new Exception("The server did not return a sign-in token.");
        }
        TokenStorage.saveToken(token.asText());
    }

    public JsonNode getProfile() throws Exception {
        return ApiRequest.send("GET", "/auth/me", null);
    }

    public JsonNode updateProfile(String fullName, String email) throws Exception {
        return ApiRequest.send("PUT", "/auth/me", Map.of("full_name", fullName, "email", email));
    }

    public JsonNode changePassword(String currentPassword, String newPassword) throws Exception {
        return ApiRequest.send("POST", "/auth/change-password",
                Map.of("current_password", currentPassword, "new_password", newPassword));
    }

    public JsonNode getAdminProfile() throws Exception {
        return ApiRequest.send("GET", "/admin/me", null);
    }
}
