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

  public static String requireSub(GatewayHttpRequest req) {
    String sub = extractSub(req);
//    if (sub == null || sub.isBlank()) {
//      // 1안: 공통 예외로 던지기
//      throw new GlobalCustomException(
//          GlobalExceptionCode.UNAUTHORIZED.getCode(), "Missing sub claim");
//    }
    return sub;
  }
}
