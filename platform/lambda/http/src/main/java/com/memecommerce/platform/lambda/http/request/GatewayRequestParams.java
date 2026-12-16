package com.memecommerce.platform.lambda.http.request;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import java.util.Optional;

public class GatewayRequestParams {
  private GatewayRequestParams() {}

  public static String pathParamOrEmpty(ApiGwV2RequestAdapter req, String name) {
    return Optional.ofNullable(req.pathParam(name)).map(String::trim).orElse("");
  }

  public static String queryParamOrEmpty(ApiGwV2RequestAdapter req, String name) {
    return Optional.ofNullable(req.queryParam(name)).map(String::trim).orElse("");
  }

  public static String requirePathParam(ApiGwV2RequestAdapter req, String name) {
    String v = pathParamOrEmpty(req, name);
    if (v.isEmpty()) {
      throw new GlobalCustomException(
          GlobalExceptionCode.VALIDATION_ERROR, "필수 경로 값이 누락되었습니다: " + name);
    }
    return v;
  }

  public static String requireQueryParam(ApiGwV2RequestAdapter req, String name) {
    String v = queryParamOrEmpty(req, name);
    if (v.isEmpty()) {
      throw new GlobalCustomException(
          GlobalExceptionCode.VALIDATION_ERROR, "필수 쿼리 값이 누락되었습니다: " + name);
    }
    return v;
  }
}
