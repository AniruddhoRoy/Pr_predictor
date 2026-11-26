package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.send;

public class PlanApi {
    public JsonNode listPlans() throws Exception {
        return send("GET", "/plan", null);
    }

    public JsonNode getPlan(String planId) throws Exception {
        return send("GET", "/plan/" + planId, null);
    }

    public JsonNode listPurchases() throws Exception {
        return send("GET", "/plan/purchases", null);
    }

    public JsonNode purchasePlan(String planId) throws Exception {
        return send("POST", "/plan/" + planId + "/purchase", null);
    }

    // Admin operations
    public JsonNode createPlan(String name, long addedLimits, BigDecimal cost, String currency, String status)
            throws Exception {
        return send("POST", "/plan", planBody(name, addedLimits, cost, currency, status));
    }

    public JsonNode updatePlan(String planId, String name, long addedLimits, BigDecimal cost, String currency,
                               String status) throws Exception {
        return send("PUT", "/plan/" + planId, planBody(name, addedLimits, cost, currency, status));
    }

    public void deletePlan(String planId) throws Exception {
        send("DELETE", "/plan/" + planId, null);
    }

    private Map<String, Object> planBody(String name, long addedLimits, BigDecimal cost, String currency,
                                         String status) {
        return Map.of("name", name, "added_limits", addedLimits, "cost", cost, "currency", currency, "status", status);
    }
}
