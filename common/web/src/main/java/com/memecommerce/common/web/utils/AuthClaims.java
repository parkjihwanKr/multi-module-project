package com.memecommerce.common.web.utils;

import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import java.util.Map;

public final class AuthClaims {

  private static final String SUB = "sub";

  private AuthClaims() {}

  public static String extractSub(GatewayHttpRequest req) {
    if (req == null) return null;
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) return null;

    Object v = claims.get(SUB);
    return (v instanceof String s) ? s : null;
  }
}
