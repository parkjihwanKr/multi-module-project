package com.memecommerce.notifcation.infra.constants;

public class NotificationDdbConstants {
  private NotificationDdbConstants(){}

  public static final String FIELD_ID = "id";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_AUDIENCE_TYPE = "audienceType";
  public static final String FIELD_CHANNEL = "channel";
  public static final String FIELD_TARGET_KEY = "targetKey";
  public static final String FIELD_TITLE = "title";
  public static final String FIELD_MESSAGE = "message";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  public static final String SET_STATUS_DATE_NOW
      = "SET #status = :target, #updatedAt = :now, #deliveredAt = :now";
  public static final String SET_STATUS_UPDATED_AT_NOW
      = "SET #status = :target, #updatedAt = :now";
}
