package com.memecommerce.platform.aws.cognito;

public class CognitoConstants {
  private CognitoConstants() {}
  public static final String HTTPS = "https://";
  public static final String HTTP = "http://";
  public static final String OAUTH2_AUTHORIZE = "/oauth2/authorize";
  public static final String OAUTH2_TOKEN     = "/oauth2/token";
  public static final String OAUTH2_REVOKE    = "/oauth2/revoke";
  public static final String OIDC_WELL_KNOWN  = "/.well-known/openid-configuration";

  public static final String COGNITO_DOMAIN = "COGNITO_DOMAIN";
  public static final String COGNITO_CLIENT_ID = "COGNITO_CLIENT_ID";
  public static final String COGNITO_CLIENT_SECRET = "COGNITO_CLIENT_SECRET";
  public static final String REDIRECT_URI = "REDIRECT_URI";
  public static final String REDIRECT_AFTER_LOGIN = "REDIRECT_AFTER_LOGIN";
  public static final String REDIRECT_AFTER_LOGOUT = "REDIRECT_AFTER_LOGOUT";
  public static final String COOKIE_DOMAIN = "COOKIE_DOMAIN";
  public static final String REFRESH_TTL_SEC = "REFRESH_TTL_SEC";

}
