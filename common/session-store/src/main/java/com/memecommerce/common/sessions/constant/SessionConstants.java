package com.memecommerce.common.sessions.constant;

public class SessionConstants {
  public static final String CREATED_AT = "createdAt";
  public static final String EXPIRES_AT = "expiresAt";
  public static final String SESSION_ID = "sessionId"; // SK
  public static final String USER_SUB = "userSub";
  public static final String REFRESH_TOKEN = "refreshToken";
  public static final String UNKNOWN_USER_SUB = "unknown-sub";
  public static final String DDB_TABLE_SESSIONS = "DDB_TABLE_SESSIONS";
  public static final String MY_SESSION_TABLE = "memecommerce-sessions";
  // 웹, 모바일 2개 세션 운용을 위해 당장 CURRENT로
  public static final String MOBILE_PREFIX_SESSION_ID_ = "mobile";
  public static final String WEB_PREFIX_SESSION_ID_ = "web";
  public static final String ENV_SESSION_TTL_SEC = "SESSION_TTL_SEC";
  public static final String A_USER_SUB    = "userSub";     // PK
  public static final String A_SESSION_ID  = "sessionId";
  public static final String A_REFRESH     = "refreshToken";
  public static final String A_CREATED_AT  = "createdAt";
  public static final String A_UPDATED_AT  = "updatedAt";
  public static final String A_EXPIRES_AT  = "expiresAt";
  public static final String A_TTL         = "ttl";
  public static final String ENV_TABLE = "DDB_TABLE_SESSIONS";
  public static final String ENV_REGION = "AWS_REGION";
}
