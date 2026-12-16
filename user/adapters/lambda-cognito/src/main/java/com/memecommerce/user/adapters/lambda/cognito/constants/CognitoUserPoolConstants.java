package com.memecommerce.user.adapters.lambda.cognito.constants;

/**
 * Cognito UserPool 트리거 모듈에서 공통으로 쓰는 실제 상수 모음.
 *
 * - 환경 변수 값 자체는 설정에 따라 바뀌므로 여기서 읽지 않는다.
 * - 환경 키 / 기본값 / 트리거 출처 / 클레임 네임스페이스 같은 변하지 않는 문자열만 둔다.
 */
public final class CognitoUserPoolConstants {

  private CognitoUserPoolConstants() {}

  /** 트리거 출처 */
  public static final class TriggerSource {
    private TriggerSource() {}

    // 사전 가입 핸들러
    public static final String PRE_SIGN_UP_EXTERNAL_PROVIDER = "PreSignUp_ExternalProvider";

    // 가입 확정 핸들러: startsWith("PostConfirmation_")로 검사 중
    public static final String POST_CONFIRMATION_PREFIX = "PostConfirmation_";
    public static final String POST_AUTHENTICATION_PREFIX = "PostAuthentication_";
  }

  /** 환경 키와 기본값 */
  public static final class Env {
    private Env() {}

    // 공통 리전 기본값
    public static final String AWS_REGION = "AWS_REGION";
    public static final String DEFAULT_REGION = "ap-northeast-2";

    // 인증 후 핸들러
    public static final String USER_TABLE = "USER_TABLE";
    public static final String DEFAULT_USER_TABLE = "memeowhub-users";

    public static final String SESSIONS_TABLE = "SESSIONS_TABLE";
    public static final String DEFAULT_SESSIONS_TABLE = "memeowhub-sessions";

    // 가입 확정 핸들러
    public static final String USERS_TABLE = "USERS_TABLE";
    public static final String DEFAULT_USERS_TABLE = "memeowhub-users";

    public static final String USERS_TABLE_PK = "USERS_TABLE_PK";
    public static final String DEFAULT_USERS_TABLE_PK = "sub";

    public static final String USER_POOL_ID = "USER_POOL_ID";
    public static final String DEFAULT_USER_POOL_ID = "ap-northeast-2_xxxxx";

    // 예열 / OIDC
    public static final String COGNITO_ISSUER = "COGNITO_ISSUER";
    public static final String COGNITO_DOMAIN = "COGNITO_DOMAIN";
    public static final String TOKEN_URL = "TOKEN_URL";
    public static final String WARMUP_TOUCH_URL = "WARMUP_TOUCH_URL";
    public static final String DEFAULT_WARMUP_TOUCH_URL = "";
  }

  /** Cognito 사용자 속성 키 */
  public static final class Attr {
    private Attr() {}

    // 공통
    public static final String SUB = "sub";
    public static final String EMAIL = "email";
    public static final String NICKNAME = "nickname";
    public static final String NAME = "name";
    public static final String GENDER = "gender";
    public static final String PHONE_NUMBER = "phone_number";
    public static final String ADDRESS = "address";
    public static final String IDENTITIES = "identities";

    // 사전 가입 핸들러
    public static final String EMAIL_VERIFIED = "email_verified";

    // 사용자 지정 속성 키
    public static final String CUSTOM_ROLE = "custom:role";
    public static final String CUSTOM_ID = "custom:id";
    public static final String CUSTOM_NICKNAME = "custom:nickname";
    public static final String CUSTOM_PUB_ID = "custom:pubId";
  }

  /** 토큰 생성 전 핸들러에서 사용하는 클레임 네임스페이스 */
  public static final class Claims {
    private Claims() {}

    public static final String NAMESPACE = "https://memeowhub.com/claims";

    public static final String USER_ID = NAMESPACE + ":user_id";
    public static final String ROLE = NAMESPACE + ":role";
    public static final String EMAIL = NAMESPACE + ":email";
    public static final String NICKNAME = NAMESPACE + ":nickname";
    public static final String PUB_ID = NAMESPACE + ":pub_id";
    public static final String ID = NAMESPACE + ":id";
    public static final String NAME = NAMESPACE + ":name";
  }

  /** 역할 기본값 */
  public static final class Role {
    private Role() {}

    // 가입 확정 핸들러에서 "ROLE_USER"로 저장
    public static final String ROLE_USER = "ROLE_USER";

    // 토큰 생성 전 핸들러에서 기본 역할 "USER"
    public static final String DEFAULT_ROLE = "USER";
  }
}
