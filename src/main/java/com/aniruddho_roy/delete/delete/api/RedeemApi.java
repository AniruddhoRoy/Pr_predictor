package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.send;

public class RedeemApi {
    public JsonNode redeemCode(String code) throws Exception {
        return send("POST", "/redeem/use", Map.of("code", code));
    }

    // Admin operations
    public JsonNode listCodes() throws Exception {
        return send("GET", "/redeem", null);
    }

    public JsonNode getCode(String codeId) throws Exception {
        return send("GET", "/redeem/" + codeId, null);
    }

    public JsonNode createCode(String code, long addedLimits, String purpose, String status, long maxRedemptions)
            throws Exception {
        return send("POST", "/redeem", codeBody(code, addedLimits, purpose, status, maxRedemptions));
    }

    public JsonNode updateCode(String codeId, String code, long addedLimits, String purpose, String status,
                               long maxRedemptions) throws Exception {
        return send("PUT", "/redeem/" + codeId, codeBody(code, addedLimits, purpose, status, maxRedemptions));
    }

    public void deleteCode(String codeId) throws Exception {
        send("DELETE", "/redeem/" + codeId, null);
    }

    private Map<String, Object> codeBody(String code, long addedLimits, String purpose, String status,
                                         long maxRedemptions) {
        Map<String, Object> body = new HashMap<>();
        body.put("code", code);
        body.put("added_limits", addedLimits);
        body.put("purpose", purpose);
        body.put("status", status);
        body.put("max_redemptions", maxRedemptions);
        return body;
    }
}
