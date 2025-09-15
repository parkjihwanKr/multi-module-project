package com.memecommerce.common.warmup.cognito;

public class CognitoConstants {
  private CognitoConstants() {}
  public static final String HTTPS = "https://";
  public static final String HTTP = "http://";
  public static final String OAUTH2_AUTHORIZE = "/oauth2/authorize";
  public static final String OAUTH2_TOKEN     = "/oauth2/token";
  public static final String OAUTH2_REVOKE    = "/oauth2/revoke";
  public static final String OIDC_WELL_KNOWN  = "/.well-known/openid-configuration";
}
