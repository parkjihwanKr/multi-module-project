package com.memecommerce.platform.lambda.http.auth;

import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import java.util.Map;

public final class AuthClaims {

  private static final String SUB = "sub";
  private static final String PUB_ID = "pubId";
  private static final String NICKNAME = "nickname";
  private static final String CUSTOM_PUB_ID = "custom:pubId";
  private static final String CUSTOM_NICKNAME = "custom:nickname";

  // Cognito Pre Token Generation에서 실제로 넣는 claim 이름과 맞춰야 한다.
  private static final String ROLE = "https://memeowhub.com/claims:role";
  private static final String NAMESPACED_PUB_ID = "https://memeowhub.com/claims:pub_id";
  private static final String NAMESPACED_NICKNAME = "https://memeowhub.com/claims:nickname";
  private static final String FALLBACK_ROLE = "role";
  private static final String CUSTOM_ROLE = "custom:role";

  private AuthClaims() {}


  // TODO : GatewayHttpRequest는 인터페이스임으로 Contract로 뺄 것
  public static String extractSub(GatewayHttpRequest req) {
    if (req == null) {
      return null;
    }

    return claimAsString(req.claims(), SUB);
  }

  public static String extractRole(GatewayHttpRequest req) {
    if (req == null) {
      return null;
    }

    Map<String, Object> claims = req.claims();

    String namespacedRole = claimAsString(claims, ROLE);
    if (namespacedRole != null) {
      return namespacedRole;
    }

    String customRole = claimAsString(claims, CUSTOM_ROLE);
    if (customRole != null) {
      return customRole;
    }

    return claimAsString(claims, FALLBACK_ROLE);
  }

  public static String extractPubId(GatewayHttpRequest req) {
    if (req == null) {
      return null;
    }

    Map<String, Object> claims = req.claims();
    String namespacedPubId = claimAsString(claims, NAMESPACED_PUB_ID);
    if (namespacedPubId != null) {
      return namespacedPubId;
    }

    String customPubId = claimAsString(claims, CUSTOM_PUB_ID);
    if (customPubId != null) {
      return customPubId;
    }

    return claimAsString(claims, PUB_ID);
  }

  public static String extractNickname(GatewayHttpRequest req) {
    if (req == null) {
      return null;
    }

    Map<String, Object> claims = req.claims();
    String namespacedNickname = claimAsString(claims, NAMESPACED_NICKNAME);
    if (namespacedNickname != null) {
      return namespacedNickname;
    }

    String customNickname = claimAsString(claims, CUSTOM_NICKNAME);
    if (customNickname != null) {
      return customNickname;
    }

    return claimAsString(claims, NICKNAME);
  }

  private static String claimAsString(Map<String, Object> claims, String key) {
    if (claims == null || claims.isEmpty()) {
      return null;
    }

    Object value = claims.get(key);
    if (value == null) {
      return null;
    }

    String text = String.valueOf(value).trim();
    return text.isEmpty() ? null : text;
  }
}
