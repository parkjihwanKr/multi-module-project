package com.memecommerce.user.adapters.lambda.auth.callback.constants;

/**
 * lambda-auth 모듈 내부 핸들러들이 공유하는 웹/인프라 전용 상수
 */
public final class AuthLambdaConstants {

  private AuthLambdaConstants() {}

  public static final class Http {
    public static final int REDIRECT_STATUS = 302;
    public static final String DEFAULT_SCOPE = "openid email profile aws.cognito.signin.user.admin";

    // 중복 제거 및 가독성을 위한 응답 헤더 공통화
    public static final java.util.Map<String, String> NO_STORE_HEADERS = java.util.Map.of(
        "Pragma", "no-cache",
        "Cache-Control", "no-store"
    );
  }

  public static final class Cookie {
    public static final String SESSION_ID = "__Host-sessionId";
    public static final String LEGACY_SESSION_ID = "sessionId";
    public static final int DELETE_MAX_AGE = 0; // 쿠키 삭제용 만료 시간
  }

  public static final class Idp {
    public static final String DEFAULT_KAKAO = "Kakao";
  }
}