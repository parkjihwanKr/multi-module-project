package com.memecommerce.common.sessions.constant;

public class SessionConstants {
  public static final String MY_SESSION_TABLE = "memecommerce-sessions";
  // 웹, 모바일 2개 세션 운용을 위해 당장 CURRENT로
  public static final String MOBILE_PREFIX_SESSION_ID_ = "mobile";
  public static final String WEB_PREFIX_SESSION_ID_ = "web";
  public static final String A_USER_SUB    = "userSub";     // PK
  public static final String A_SESSION_ID  = "sessionId";
}
