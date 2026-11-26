package com.aniruddho_roy.delete.delete.api;

import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class UserApi {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS)).build();

    // ---------- any logged-in user ----------

    /** GET /user (pass null or "" to list everyone, or text to search name/email). Returns a JSON array. */
    public JsonNode listUsers(String search) throws Exception {
        String path = "/user";
        if (search != null && !search.isBlank()) {
            path += "?q=" + URLEncoder.encode(search.trim(), StandardCharsets.UTF_8);
        }
        return send("GET", path, null);
    }

    /** GET /user/me/credits */
    public JsonNode myCredits() throws Exception {
        return send("GET", "/user/me/credits", null);
    }

    /** GET /user/me/summary */
    public JsonNode mySummary() throws Exception {
        return send("GET", "/user/me/summary", null);
    }

    /** GET /user/{id} */
    public JsonNode getUser(long userId) throws Exception {
        return send("GET", "/user/" + userId, null);
    }

    // ---------- admin only ----------

    /** POST /user */
    public JsonNode createUser(String fullName, String email, String password, boolean isAdmin) throws Exception {
        return send("POST", "/user", Map.of(
                "full_name", fullName,
                "email", email,
                "password", password,
                "is_admin", isAdmin));
    }

    /**
     * PUT /user/{id}. Put only what you want to change in the map, e.g.
     * Map.of("full_name", "New Name") or Map.of("is_admin", true) or Map.of("password", "newpass123").
     */
    public JsonNode updateUser(long userId, Map<String, Object> changes) throws Exception {
        return send("PUT", "/user/" + userId, new HashMap<>(changes));
    }

    /** DELETE /user/{id} (only works for users with no related records). */
    public void deleteUser(long userId) throws Exception {
        send("DELETE", "/user/" + userId, null);
    }

    // ---------- one shared request method ----------

    private JsonNode send(String method, String path, Map<String, Object> body) throws Exception {
        String token = TokenStorage.getToken(); // <- use your TokenStorage's getter name
        if (token == null || token.isBlank()) {
            throw new Exception("Please sign in first.");
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(API_SERVER_URL + path))
                .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token);

        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        }

        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();

        // an empty body is fine on success (e.g. DELETE)
        JsonNode data;
        if (response.body() == null || response.body().isBlank()) {
            data = json.createObjectNode();
        } else {
            try {
                data = json.readTree(response.body());
            } catch (JsonProcessingException error) {
                throw new Exception("The server returned an invalid response.");
            }
        }

        if (status == 401) throw new Exception("Your session expired. Please sign in again.");
        if (status == 403) throw new Exception("You don't have permission to do that.");
        if (status == 404) throw new Exception("User not found.");
        if (status >= 400) {
            JsonNode detail = data.path("detail");
            if (detail.isArray() && !detail.isEmpty()) detail = detail.get(0).path("msg");
            throw new Exception(detail.isTextual() && !detail.asText().isBlank()
                    ? detail.asText() : "Something Broken when using " + method + " request");
        }
        return data;
    }
}