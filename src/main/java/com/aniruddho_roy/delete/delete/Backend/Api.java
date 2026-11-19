package com.aniruddho_roy.delete.delete.Backend;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class Api {
    public static final ObjectMapper JSON = new ObjectMapper();
    public String baseUrl = System.getenv().getOrDefault("API_URL", "http://127.0.0.1:8000");
    public volatile String token;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public JsonNode get(String path) throws Exception { return request("GET", path, null); }
    public JsonNode post(String path, JsonNode body) throws Exception { return request("POST", path, body); }
    public JsonNode put(String path, JsonNode body) throws Exception { return request("PUT", path, body); }
    public JsonNode delete(String path) throws Exception { return request("DELETE", path, null); }

    public JsonNode request(String method, String path, JsonNode body) throws Exception {
        var uri = URI.create(baseUrl.replaceAll("/+$", "") + path);
        if (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme()))
            throw new IllegalArgumentException("Use an http:// or https:// server address.");
        var builder = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(120))
                .header("Accept", "application/json").header("Content-Type", "application/json");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        var response = http.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString());
        JsonNode result;
        try { result = JSON.readTree(response.body()); }
        catch (Exception e) { throw new ApiError(response.statusCode(), "Server returned an unreadable response."); }
        if (response.statusCode() >= 400) {
            var detail = result.path("detail");
            String message = detail.isTextual() ? detail.asText() : "Request failed (" + response.statusCode() + ").";
            if (detail.isArray()) {
                var errors = new StringBuilder();
                for (var error : detail) {
                    var loc = error.path("loc");
                    errors.append(loc.isEmpty() ? "" : loc.get(loc.size() - 1).asText() + ": ")
                            .append(error.path("msg").asText()).append("\n");
                }
                message = errors.toString().strip();
            }
            throw new ApiError(response.statusCode(), message);
        }
        return result == null ? NullNode.instance : result;
    }
    public static ObjectNode data(Object... values) {
        var node = JSON.createObjectNode();
        for (int i = 0; i < values.length; i += 2) node.set((String) values[i], JSON.valueToTree(values[i + 1]));
        return node;
    }
    public static String text(JsonNode node, String key) {
        if (node == null || node.path(key).isNull() || node.path(key).isMissingNode()) return "";
        var value = node.path(key);
        if (value.isArray()) {
            var values = new java.util.ArrayList<String>();
            value.forEach(v -> values.add(v.asText()));
            return String.join(", ", values);
        }
        return value.asText();
    }
    public static String id(JsonNode node) { return text(node, "id"); }
    public static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
    public static class ApiError extends RuntimeException {
        public final int status;
        public ApiError(int status, String message) { super(message); this.status = status; }
    }
}
