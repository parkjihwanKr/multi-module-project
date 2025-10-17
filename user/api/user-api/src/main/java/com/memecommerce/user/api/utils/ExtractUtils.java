package com.memecommerce.user.api.utils;

import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import java.util.Map;

public class ExtractUtils {
  public static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }
}
