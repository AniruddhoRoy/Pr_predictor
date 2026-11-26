package com.aniruddho_roy.delete.delete.api;

import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class AuthApi {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS)).build();

    public void register(String fullName, String email, String password) throws Exception {
        post("/auth/register", Map.of("full_name", fullName, "email", email, "password", password));
    }

    public void login(String email, String password) throws Exception {
        JsonNode token = post("/auth/login", Map.of("email", email, "password", password)).path("access_token");
        if (!token.isTextual() || token.asText().isBlank()) {
            throw new Exception("The server did not return a sign-in token.");
        }
        TokenStorage.saveToken(token.asText());
    }

    private JsonNode post(String path, Map<String, String> body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(API_SERVER_URL + path))
                .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode data;
        try {
            data = json.readTree(response.body());
        } catch (JsonProcessingException error) {
            throw new Exception("The server returned an invalid response.");
        }
        if (data == null || !data.isObject()) {
            throw new Exception("The server returned an invalid response.");
        }
        if(response.statusCode()==401){
            throw new Exception("Invalid email or password");
        }
        if(response.statusCode()==409){
            throw new Exception("Email is already registered");
        }
        if (response.statusCode() >= 400) {
            throw new Exception("Something Broken when using post request");
        }
        return data;
    }
}
