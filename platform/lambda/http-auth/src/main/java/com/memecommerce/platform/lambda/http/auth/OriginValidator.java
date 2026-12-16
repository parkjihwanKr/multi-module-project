package com.memecommerce.platform.lambda.http.auth;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;

public final class OriginValidator {

  private OriginValidator() {}

  public static void requireAllowedOrigin(Map<String, String> headers, String allowedOrigin) {
    if (allowedOrigin == null || allowedOrigin.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.PLATFORM_CONFIGURATION_ERROR, "CORS_ORIGIN 설정이 필요합니다.");
    }
    String origin = HttpHeaders.readIgnoreCase(headers, "Origin");
    if (origin == null || origin.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.ORIGIN_FORBIDDEN, "Origin 헤더는 필수입니다.");
    }
    if (!normalize(origin).equals(normalize(allowedOrigin))) {
      throw new GlobalCustomException(GlobalExceptionCode.ORIGIN_FORBIDDEN, "허용하지 않는 요청 출처입니다.");
    }
  }

  private static String normalize(String value) {
    try {
      URI uri = new URI(value.trim());
      if (uri.getScheme() == null || uri.getHost() == null || uri.getUserInfo() != null
          || (uri.getRawPath() != null && !uri.getRawPath().isEmpty())
          || uri.getRawQuery() != null || uri.getRawFragment() != null) {
        throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "요청 출처 형식이 올바르지 않습니다.");
      }
      return uri.getScheme().toLowerCase() + "://" + uri.getAuthority().toLowerCase();
    } catch (URISyntaxException e) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "요청 출처 형식이 올바르지 않습니다.", e);
    }
  }
}
