package com.memecommerce.user.triggers.cognito.userpool.constants;

/**
 * Cognito UserPool Trigger 모듈에서 공통으로 쓰는 "진짜 상수" 모음.
 *
 * - 환경변수 값 자체(System.getenv로 읽는 결과)는 런타임 설정이므로 여기서 읽지 않는다.
 * - 대신 ENV KEY / DEFAULT / TriggerSource / Claim namespace 같은 "변하지 않는 문자열"만 둔다.
 */
public final class CognitoUserPoolConstants {

  private CognitoUserPoolConstants() {}

  /** TriggerSource */
  public static final class TriggerSource {
    private TriggerSource() {}

    // PreSignupHandler
    public static final String PRE_SIGN_UP_EXTERNAL_PROVIDER = "PreSignUp_ExternalProvider";

    // PostConfirmationHandler: startsWith("PostConfirmation_") 로 검사 중
    public static final String POST_CONFIRMATION_PREFIX = "PostConfirmation_";
  }

  /** Env keys + defaults */
  public static final class Env {
    private Env() {}

    // 공통 region default
    public static final String AWS_REGION = "AWS_REGION";
    public static final String DEFAULT_REGION = "ap-northeast-2";

    // PostAuthHandler
    public static final String USER_TABLE = "USER_TABLE";
    public static final String DEFAULT_USER_TABLE = "memecommerce-users";

    public static final String SESSIONS_TABLE = "SESSIONS_TABLE";
    public static final String DEFAULT_SESSIONS_TABLE = "memecommerce-sessions";

    // PostConfirmHandler
    public static final String USERS_TABLE = "USERS_TABLE";
    public static final String DEFAULT_USERS_TABLE = "memecommerce-users";

    public static final String USERS_TABLE_PK = "USERS_TABLE_PK";
    public static final String DEFAULT_USERS_TABLE_PK = "sub";

    public static final String USER_POOL_ID = "USER_POOL_ID";
    public static final String DEFAULT_USER_POOL_ID = "ap-northeast-2_xxxxx";

    // Warmup / OIDC
    public static final String COGNITO_ISSUER = "COGNITO_ISSUER";
    public static final String COGNITO_DOMAIN = "COGNITO_DOMAIN";
    public static final String TOKEN_URL = "TOKEN_URL";
    public static final String WARMUP_TOUCH_URL = "WARMUP_TOUCH_URL";
    public static final String DEFAULT_WARMUP_TOUCH_URL = "";
  }

  /** Cognito userAttributes keys */
  public static final class Attr {
    private Attr() {}

    // 공통
    public static final String SUB = "sub";
    public static final String EMAIL = "email";
    public static final String IDENTITIES = "identities";

    // PreSignupHandler
    public static final String EMAIL_VERIFIED = "email_verified";

    // Custom attribute keys
    public static final String CUSTOM_ROLE = "custom:role";
  }

  /** Claim namespace used in PreTokenGenerationHandler */
  public static final class Claims {
    private Claims() {}

    public static final String NAMESPACE = "https://baegobiseu.com/claims";

    public static final String USER_ID = NAMESPACE + ":user_id";
    public static final String ROLE = NAMESPACE + ":role";
    public static final String EMAIL = NAMESPACE + ":email";
  }

  /** Role defaults */
  public static final class Role {
    private Role() {}

    // PostConfirmationHandler에서 "ROLE_USER"로 저장
    public static final String ROLE_USER = "ROLE_USER";

    // PreTokenGenerationHandler에서 기본 role "USER"
    public static final String DEFAULT_ROLE = "USER";
  }
}