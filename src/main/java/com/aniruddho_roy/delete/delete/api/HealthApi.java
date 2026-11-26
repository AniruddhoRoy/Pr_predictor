package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;

public class HealthApi {
    public JsonNode check() throws Exception {
        return ApiRequest.send("GET", "/health", null);
    }
}
