package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.sendAuthenticated;

public class UserApi {
    // ---------- any logged-in user ----------

    /** GET /user (pass null or "" to list everyone, or text to search name/email). Returns a JSON array. */
    public JsonNode listUsers(String search) throws Exception {
        return listUsers(search, 50, 0);
    }

    public JsonNode listUsers(String search, int limit, int offset) throws Exception {
        String path = "/user?limit=" + limit + "&offset=" + offset;
        if (search != null && !search.isBlank()) {
            path += "&q=" + URLEncoder.encode(search.trim(), StandardCharsets.UTF_8);
        }
        return sendAuthenticated("GET", path, null);
    }

    /** GET /user/me/credits */
    public JsonNode myCredits() throws Exception {
        return sendAuthenticated("GET", "/user/me/credits", null);
    }

    /** GET /user/me/summary */
    public JsonNode mySummary() throws Exception {
        return sendAuthenticated("GET", "/user/me/summary", null);
    }

    /** GET /user/{id} */
    public JsonNode getUser(long userId) throws Exception {
        return getUser(Long.toString(userId));
    }

    public JsonNode getUser(String userId) throws Exception {
        return sendAuthenticated("GET", "/user/" + userId, null);
    }

    // ---------- admin only ----------

    /** POST /user */
    public JsonNode createUser(String fullName, String email, String password, boolean isAdmin) throws Exception {
        return sendAuthenticated("POST", "/user", Map.of(
                "full_name", fullName,
                "email", email,
                "password", password,
                "is_admin", isAdmin));
    }

    /** PUT /user/{id} requires full_name and email. password and is_admin are optional. */
    public JsonNode updateUser(long userId, Map<String, Object> changes) throws Exception {
        return updateUser(Long.toString(userId), changes);
    }

    public JsonNode updateUser(String userId, Map<String, Object> changes) throws Exception {
        return sendAuthenticated("PUT", "/user/" + userId, new HashMap<>(changes));
    }

    /** DELETE /user/{id} (only works for users with no related records). */
    public void deleteUser(long userId) throws Exception {
        deleteUser(Long.toString(userId));
    }

    public void deleteUser(String userId) throws Exception {
        sendAuthenticated("DELETE", "/user/" + userId, null);
    }
}
