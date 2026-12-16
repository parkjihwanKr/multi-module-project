package com.memecomerce.session.infra.constants;

public final class SessionDbConstants {
  private SessionDbConstants() {}

  public static final String USER_SUB = "userSub";
  public static final String SESSION_TYPE = "sessionType";
  public static final String SESSION_ID = "sessionId";
  public static final String REFRESH_TOKEN = "refreshToken";
  public static final String ROLE = "role";
  public static final String PUB_ID = "pubId";
  public static final String NICKNAME = "nickname";
  public static final String CREATED_AT = "createdAt";
  public static final String UPDATED_AT = "updatedAt";
  public static final String EXPIRES_AT = "expiresAt";

  public static final String SESSION_ID_INDEX = "sessionId-index";

  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_SESSION_TYPE = "#sessionType";
  public static final String NAME_SESSION_ID = "#sessionId";

  public static final String VALUE_SESSION_ID = ":sessionId";

  public static final String CONDITION_NOT_EXISTS_SESSION =
      "attribute_not_exists(#userSub) AND attribute_not_exists(#sessionType)";
  public static final String KEY_CONDITION_SESSION_ID = "#sessionId = :sessionId";
}
