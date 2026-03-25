package com.memecommerce.platform.adapters.lambda.request;

import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import java.util.Optional;

public class GatewayRequestParams {
  private GatewayRequestParams() {}

  public static String pathParamOrEmpty(ApiGwV2RequestAdapter req, String name) {
    return Optional.ofNullable(req.pathParam(name))
        .map(String::trim)
        .orElse("");
  }

  public static String queryParamOrEmpty(ApiGwV2RequestAdapter req, String name) {
    return Optional.ofNullable(req.queryParam(name))
        .map(String::trim)
        .orElse("");
  }

  public static String requirePathParam(ApiGwV2RequestAdapter req, String name) {
    String v = pathParamOrEmpty(req, name);
    if (v.isEmpty()) {
      throw new IllegalArgumentException("Missing path param: " + name);
    }
    return v;
  }

  public static String requireQueryParam(ApiGwV2RequestAdapter req, String name) {
    String v = queryParamOrEmpty(req, name);
    if (v.isEmpty()) {
      throw new IllegalArgumentException("Missing query param: " + name);
    }
    return v;
  }
}
