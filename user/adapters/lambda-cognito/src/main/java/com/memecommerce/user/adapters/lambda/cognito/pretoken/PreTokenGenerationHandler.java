package com.memecommerce.user.adapters.lambda.cognito.pretoken;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.user.adapters.lambda.cognito.constants.CognitoUserPoolConstants;
import java.util.HashMap;
import java.util.Map;

public class PreTokenGenerationHandler implements
    RequestHandler<Map<String, Object>, Map<String, Object>> {

  @Override
  @SuppressWarnings("unchecked")
  public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
    long entire_t0 = System.nanoTime();

    Map<String, Object> request = (Map<String, Object>) event.get("request");
    Map<String, String> userAttributes = (Map<String, String>) request.get("userAttributes");

    try {
      String sub = userAttributes.get(CognitoUserPoolConstants.Attr.SUB);
      String email = userAttributes.get(CognitoUserPoolConstants.Attr.EMAIL);

      String role = userAttributes.getOrDefault(
          CognitoUserPoolConstants.Attr.CUSTOM_ROLE,
          CognitoUserPoolConstants.Role.DEFAULT_ROLE);

      String nickname = userAttributes.getOrDefault(
          CognitoUserPoolConstants.Attr.CUSTOM_NICKNAME,
          "");

      String pubId = userAttributes.getOrDefault(
          CognitoUserPoolConstants.Attr.CUSTOM_PUB_ID,
          "");

      context.getLogger().log(
          "sub : " + sub + " email : " + email + " role : " + role
              + " nickname : " + nickname + " pubId : " + pubId);

      Map<String, Object> response = (Map<String, Object>) event.get("response");
      if (response == null) {
        response = new HashMap<>();
        event.put("response", response);
      }

      Map<String, Object> claimsOverrideDetails =
          (Map<String, Object>) response.get("claimsOverrideDetails");

      if (claimsOverrideDetails == null) {
        claimsOverrideDetails = new HashMap<>();
        response.put("claimsOverrideDetails", claimsOverrideDetails);
      }

      Map<String, String> claimsToAddOrOverride =
          (Map<String, String>) claimsOverrideDetails.get("claimsToAddOrOverride");

      if (claimsToAddOrOverride == null) {
        claimsToAddOrOverride = new HashMap<>();
        claimsOverrideDetails.put("claimsToAddOrOverride", claimsToAddOrOverride);
      }

      // 커스텀 클레임 주입
      claimsToAddOrOverride.put(CognitoUserPoolConstants.Claims.USER_ID, sub);
      claimsToAddOrOverride.put(CognitoUserPoolConstants.Claims.EMAIL, email);
      claimsToAddOrOverride.put(CognitoUserPoolConstants.Claims.ROLE, role);
      claimsToAddOrOverride.put(CognitoUserPoolConstants.Claims.NICKNAME, nickname);
      claimsToAddOrOverride.put(CognitoUserPoolConstants.Claims.PUB_ID, pubId);

      context.getLogger().log("claimsOverrideDetails : " + claimsOverrideDetails);
    } catch (Exception e) {
      throw new RuntimeException("서버 에러", e);
    }

    long entire_t1 = System.nanoTime();
    context.getLogger().log(
        "[PreToken] entire time : " + (entire_t1 - entire_t0) / 1_000_000);

    return event;
  }
}