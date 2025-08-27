package com.memecommerce.preToken;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import java.util.HashMap;
import java.util.Map;

public class PreTokenGenerationHandler implements
    RequestHandler<Map<String, Object>, Map<String, Object>> {
  private final static String MY_DOMAIN_CLAIMS = "https://baegobiseu.com/claims";

  @Override
  public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
    Map<String, Object> request
        = (Map<String, Object>) event.get("request");
    Map<String, String> userAttributes
        = (Map<String, String>) request.get("userAttributes");

    try{
      String sub = userAttributes.get("sub");
      String email = userAttributes.get("email");
      String ageGroup = userAttributes.get("custom:age_group");

      Map<String, Object> response = (Map<String, Object>) event.get("response");
      Map<String, Object> claimsOverrideDetails =
          (Map<String, Object>) response.get("claimsOverrideDetails");

      if (claimsOverrideDetails == null) {
        claimsOverrideDetails = new java.util.HashMap<>();
        response.put("claimsOverrideDetails", claimsOverrideDetails);
      }

      Map<String, String> claimsToAddOrOverride =
          (Map<String, String>) claimsOverrideDetails.get("claimsToAddOrOverride");

      if (claimsToAddOrOverride == null) {
        claimsToAddOrOverride = new java.util.HashMap<>();
        claimsOverrideDetails.put("claimsToAddOrOverride", claimsToAddOrOverride);
      }

      // 커스텀 클레임 주입
      claimsToAddOrOverride.put(MY_DOMAIN_CLAIMS+":user_id", sub);
      claimsToAddOrOverride.put(MY_DOMAIN_CLAIMS+":role", "USER");
      claimsToAddOrOverride.put(MY_DOMAIN_CLAIMS+":email", email);
      if (ageGroup != null) {
        claimsToAddOrOverride.put(MY_DOMAIN_CLAIMS+":age_group", ageGroup);
      }
    }catch (Exception e) {
      throw new RuntimeException("서버 에러");
    }

    // 수정된 event 반환
    return event;
  }
}
