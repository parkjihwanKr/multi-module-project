package com.memecommerce.notifcation.port.usecase.constants;

public class NotificationConstants {
  private NotificationConstants(){}
  public static final String SOURCE_DOMAIN_NOTIFICATION = "notification";
  public static final String SOURCE_AGGREGATE_TYPE_BROADCAST = "BroadcastNotification";
  public static final String EVENT_TYPE_NOTIFICATION_BROADCAST_REQUESTED =
      "NOTIFICATION_BROADCAST_REQUESTED";
  public static final String CATEGORY_NOTIFICATION_BROADCAST = "NOTIFICATION_BROADCAST";
  public static final String SOURCE_DOMAIN_MEME_EMOJI = "meme-emoji";
  public static final String SOURCE_AGGREGATE_TYPE_MEME_EMOJI = "MemeEmoji";
  public static final String EVENT_TYPE_MEME_EMOJI_COMMISSION_REQUESTED =
      "MEME_EMOJI_COMMISSION_REQUESTED";
  public static final String CATEGORY_MEME_EMOJI_COMMISSION = "MEME_EMOJI_COMMISSION";
  public static final String SOURCE_DOMAIN_PRODUCT = "product";
  public static final String SOURCE_AGGREGATE_TYPE_PRODUCT = "Product";
  public static final String EVENT_TYPE_PRODUCT_DRAFT_CREATED = "PRODUCT_DRAFT_CREATED";
  public static final String CATEGORY_PRODUCT_DRAFT = "PRODUCT_DRAFT";
  public static final String EVENT_TYPE_PRODUCT_APPROVED = "PRODUCT_APPROVED";
  public static final String EVENT_TYPE_PRODUCT_REJECTED = "PRODUCT_REJECTED";
  public static final String EVENT_TYPE_PRODUCT_SOFT_DELETED = "PRODUCT_SOFT_DELETED";
  public static final String EVENT_TYPE_PRODUCT_RESTORED = "PRODUCT_RESTORED";
  public static final String CATEGORY_PRODUCT_STATUS = "PRODUCT_STATUS";
  public static final String SOURCE_DOMAIN_PROMOTION = "promotion";
  public static final String SOURCE_AGGREGATE_TYPE_PROMOTION = "Promotion";
  public static final String EVENT_TYPE_PROMOTION_DRAFT_CREATED = "PROMOTION_DRAFT_CREATED";
  public static final String CATEGORY_PROMOTION_DRAFT = "PROMOTION_DRAFT";
}
