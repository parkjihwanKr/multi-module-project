package com.memecommerce.notifcation.infra.constants;

public class NotificationDdbConstants {
  private NotificationDdbConstants(){}

  public static final String SET_STATUS_DATE_NOW
      = "SET #status = :target, #updatedAt = :now, #deliveredAt = :now";
  public static final String SET_STATUS_UPDATED_AT_NOW
      = "SET #status = :target, #updatedAt = :now";
}
