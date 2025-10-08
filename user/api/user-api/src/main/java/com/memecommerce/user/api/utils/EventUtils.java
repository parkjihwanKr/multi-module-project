package com.memecommerce.user.api.utils;

import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import java.util.Map;

public class EventUtils {
  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) return null;
    return claims.get("sub").toString();
  }
}
