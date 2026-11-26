package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.Map;

/** Frontend access to the routes that require administrator privileges. */
public class AdminApi {
    private final AuthApi auth = new AuthApi();
    private final UserApi users = new UserApi();
    private final PlanApi plans = new PlanApi();
    private final RedeemApi codes = new RedeemApi();
    private final PromptApi prompts = new PromptApi();
    private final SupportApi support = new SupportApi();

    public JsonNode getAdminProfile() throws Exception {
        return auth.getAdminProfile();
    }

    public JsonNode createUser(String fullName, String email, String password, boolean isAdmin) throws Exception {
        return users.createUser(fullName, email, password, isAdmin);
    }

    public JsonNode updateUser(String userId, Map<String, Object> changes) throws Exception {
        return users.updateUser(userId, changes);
    }

    public void deleteUser(String userId) throws Exception {
        users.deleteUser(userId);
    }

    public JsonNode createPlan(String name, long addedLimits, BigDecimal cost, String currency, String status)
            throws Exception {
        return plans.createPlan(name, addedLimits, cost, currency, status);
    }

    public JsonNode updatePlan(String planId, String name, long addedLimits, BigDecimal cost, String currency,
                               String status) throws Exception {
        return plans.updatePlan(planId, name, addedLimits, cost, currency, status);
    }

    public void deletePlan(String planId) throws Exception {
        plans.deletePlan(planId);
    }

    public JsonNode listCodes() throws Exception {
        return codes.listCodes();
    }

    public JsonNode getCode(String codeId) throws Exception {
        return codes.getCode(codeId);
    }

    public JsonNode createCode(String code, long addedLimits, String purpose, String status, long maxRedemptions)
            throws Exception {
        return codes.createCode(code, addedLimits, purpose, status, maxRedemptions);
    }

    public JsonNode updateCode(String codeId, String code, long addedLimits, String purpose, String status,
                               long maxRedemptions) throws Exception {
        return codes.updateCode(codeId, code, addedLimits, purpose, status, maxRedemptions);
    }

    public void deleteCode(String codeId) throws Exception {
        codes.deleteCode(codeId);
    }

    public JsonNode listPrompts() throws Exception {
        return prompts.listPrompts();
    }

    public JsonNode getPrompt(String promptId) throws Exception {
        return prompts.getPrompt(promptId);
    }

    public JsonNode createPrompt(String name, String prompt, String useFor, String description, boolean isActive,
                                 boolean inUse) throws Exception {
        return prompts.createPrompt(name, prompt, useFor, description, isActive, inUse);
    }

    public JsonNode updatePrompt(String promptId, String name, String prompt, String useFor, String description,
                                 boolean isActive, boolean inUse) throws Exception {
        return prompts.updatePrompt(promptId, name, prompt, useFor, description, isActive, inUse);
    }

    public JsonNode updateTicketStatus(String supportId, String status) throws Exception {
        return support.updateTicketStatus(supportId, status);
    }
}
