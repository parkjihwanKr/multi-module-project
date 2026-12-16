package com.memecommerce.platform.aws.cognito;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;

public final class HttpHeaderConstants {

  private HttpHeaderConstants() {
    throw new GlobalCustomException(GlobalExceptionCode.PLATFORM_CONFIGURATION_ERROR, "유틸리티 클래스는 생성할 수 없습니다.");
  }

  public static final String HEADER_CONNECTION = "Connection";
  public static final String HEADER_ACCEPT = "Accept";
  public static final String HEADER_ACCEPT_ENCODING = "Accept-Encoding";
  public static final String HEADER_CONTENT_TYPE = "Content-Type";
  public static final String HEADER_CONTENT_LENGTH = "Content-Length";
  public static final String HEADER_AUTHORIZATION = "Authorization";

  public static final String VALUE_KEEP_ALIVE = "keep-alive";
  public static final String VALUE_APPLICATION_JSON = "application/json";
  public static final String VALUE_GZIP = "gzip";
  public static final String VALUE_FORM_URLENCODED_UTF8 =
      "application/x-www-form-urlencoded; charset=UTF-8";

  public static final String AUTH_BASIC_PREFIX = "Basic ";
}