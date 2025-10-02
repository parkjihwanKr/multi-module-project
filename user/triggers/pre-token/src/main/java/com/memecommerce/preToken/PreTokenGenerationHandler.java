package com.memecommerce.preToken;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import java.util.Map;

public class PreTokenGenerationHandler implements
    RequestHandler<Map<String, Object>, Map<String, Object>> {
  private final static String MY_DOMAIN_CLAIMS = "https://baegobiseu.com/claims";

  @Override
  public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
    long entire_t0 = System.nanoTime();
    Map<String, Object> request
        = (Map<String, Object>) event.get("request");
    Map<String, String> userAttributes
        = (Map<String, String>) request.get("userAttributes");
    try{
      String sub = userAttributes.get("sub");
      String email = userAttributes.get("email");
      String role
          = userAttributes.getOrDefault("custom:role", "USER");

      context.getLogger().log("sub : "+sub+" email : "+email);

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
      claimsToAddOrOverride.put(MY_DOMAIN_CLAIMS + ":role", role);
      claimsToAddOrOverride.put(MY_DOMAIN_CLAIMS+":email", email);

      context.getLogger().log("claimsOverrideDetails : "+claimsOverrideDetails);
    }catch (Exception e) {
      throw new RuntimeException("서버 에러");
    }

    long entire_t1 = System.nanoTime();
    // [PostAuth] entire time : 53
    context.getLogger().log(
        "[PreToken] entire time : "+(entire_t1 - entire_t0) / 1_000_000);
    // 수정된 event 반환
    return event;
  }
}
