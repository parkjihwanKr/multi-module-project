package com.memecommerce.user.adapters.lambda.cognito.pretoken;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.user.adapters.lambda.cognito.constants.CognitoUserPoolConstants;
import java.util.HashMap;
import java.util.Map;

/** Cognito Pre Token Generation V2 handler for ID and access token claims. */
public class PreTokenGenerationHandler
    implements RequestHandler<Map<String, Object>, Map<String, Object>> {

  @Override
  @SuppressWarnings("unchecked")
  public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
    Map<String, Object> request = (Map<String, Object>) event.get("request");
    Map<String, String> attributes = (Map<String, String>) request.get("userAttributes");

    String sub = required(attributes, CognitoUserPoolConstants.Attr.SUB);
    Map<String, String> claims = new HashMap<>();
    claims.put(CognitoUserPoolConstants.Claims.USER_ID, sub);
    claims.put(
        CognitoUserPoolConstants.Claims.ID,
        attributes.getOrDefault(CognitoUserPoolConstants.Attr.CUSTOM_ID, sub));
    claims.put(
        CognitoUserPoolConstants.Claims.NAME,
        attributes.getOrDefault(CognitoUserPoolConstants.Attr.NAME, ""));
    claims.put(
        CognitoUserPoolConstants.Claims.ROLE,
        attributes.getOrDefault(
            CognitoUserPoolConstants.Attr.CUSTOM_ROLE, CognitoUserPoolConstants.Role.DEFAULT_ROLE));
    claims.put(
        CognitoUserPoolConstants.Claims.NICKNAME,
        attributes.getOrDefault(CognitoUserPoolConstants.Attr.NICKNAME, ""));
    claims.put(
        CognitoUserPoolConstants.Claims.PUB_ID,
        attributes.getOrDefault(CognitoUserPoolConstants.Attr.CUSTOM_PUB_ID, ""));

    Map<String, Object> accessTokenGeneration = new HashMap<>();
    accessTokenGeneration.put("claimsToAddOrOverride", claims);
    Map<String, Object> idTokenGeneration = new HashMap<>();
    idTokenGeneration.put("claimsToAddOrOverride", new HashMap<>(claims));
    Map<String, Object> overrides = new HashMap<>();
    overrides.put("accessTokenGeneration", accessTokenGeneration);
    overrides.put("idTokenGeneration", idTokenGeneration);

    Map<String, Object> response = (Map<String, Object>) event.get("response");
    if (response == null) {
      response = new HashMap<>();
      event.put("response", response);
    }
    response.put("claimsAndScopeOverrideDetails", overrides);
    context.getLogger().log("PreTokenGeneration V2 custom claims configured for sub=" + sub);
    return event;
  }

  private static String required(Map<String, String> attributes, String name) {
    String value = attributes.get(name);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Missing Cognito user attribute: " + name);
    }
    return value;
  }
}
