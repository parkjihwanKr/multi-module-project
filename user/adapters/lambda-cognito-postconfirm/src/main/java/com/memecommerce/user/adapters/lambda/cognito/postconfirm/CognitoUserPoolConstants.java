package com.memecommerce.user.adapters.lambda.cognito.postconfirm;

/**
 * Cognito UserPool 트리거 모듈에서 공통으로 쓰는 실제 상수 모음.

 * - 환경 변수 값 자체는 설정에 따라 바뀌므로 여기서 읽지 않는다.
 * - 환경 키 / 기본값 / 트리거 출처 / 클레임 네임스페이스 같은 변하지 않는 문자열만 둔다.
 */
public final class CognitoUserPoolConstants {
  private CognitoUserPoolConstants(){}
  public static final String POST_CONFIRMATION_PREFIX = "PostConfirmation_";
  public static final String SUB = "sub";
  public static final String EMAIL = "email";
  public static final String DEFAULT_NICKNAME = "아무개";
  public static final String NICKNAME = "nickname";
  public static final String NAME = "name";
  public static final String GENDER = "gender";
  public static final String PHONE_NUMBER = "phone_number";
  public static final String ADDRESS = "address";
  public static final String IDENTITIES = "identities";
}
