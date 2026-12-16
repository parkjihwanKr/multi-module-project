package com.memecommerce.order.infra.ddb.constants;

public final class OrderDdbTokens {
  public static final String NAME_EXPIRES_AT = "#expiresAt";
  public static final String VALUE_EXPIRES_AT = ":expiresAt";

  private OrderDdbTokens() {}

  public static final String NAME_PK = "#pk";
  public static final String NAME_ID = "#id";
  public static final String NAME_ORDER_TYPE = "#orderType";
  public static final String NAME_ST = "#st";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_ORDERED_SUB = "#orderedSub";
  public static final String NAME_SUB = "#sub";
  public static final String NAME_IDEMPOTENCY_KEY = "#idem";
  public static final String NAME_TARGET_ID = "#targetId";
  public static final String NAME_QUANTITY = "#qty";
  public static final String NAME_PAYMENT_KEY = "#paymentKey";
  public static final String NAME_PAYMENT_PROVIDER = "#paymentProvider";
  public static final String NAME_PAYMENT_METHOD = "#paymentMethod";
  public static final String NAME_AMOUNT = "#amount";
  public static final String NAME_CURRENCY = "#currency";
  public static final String NAME_RECIPIENT_NAME = "#rn";
  public static final String NAME_RECIPIENT_PHONE = "#rp";
  public static final String NAME_RECIPIENT_ADDRESS = "#ra";
  public static final String NAME_SHIPPING_MEMO = "#sm";
  public static final String NAME_ITEM_OWNER_SUB = "#itemOwnerSub";
  public static final String NAME_ITEM_OWNER_NICKNAME = "#itemOwnerNickname";
  public static final String NAME_ITEM_COVER_IMAGE_KEY = "#itemCoverImageKey";
  public static final String NAME_ITEM_NAME = "#itemName";
  public static final String NAME_ITEM_DESCRIPTION = "#itemDescription";
  public static final String NAME_PRICE = "#price";
  public static final String NAME_TOTAL_PRICE = "#totalPrice";
  public static final String NAME_CANCELLED_AT = "#cancelledAt";
  public static final String NAME_CANCEL_REASON = "#cancelReason";
  public static final String NAME_CANCEL_REASON_CODE = "#cancelReasonCode";
  public static final String NAME_CANCEL_CODE = "#cancelCode";
  public static final String NAME_DELETED_AT = "#deletedAt";
  public static final String NAME_IS_DELETED = "#isDeleted";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_VER = "#ver";
  public static final String NAME_LAST_ERROR = "#lastError";
  public static final String NAME_PAID_AT = "#paidAt";
  public static final String NAME_COMPLETED_AT = "#completedAt";
  public static final String NAME_FIELD_PREFIX = "#field";

  public static final String VALUE_PREPARE = ":prepare";
  public static final String VALUE_PAYMENT_PENDING = ":paymentPending";
  public static final String VALUE_CANCELLED = ":cancelled";
  public static final String VALUE_COMPLETED = ":completed";
  public static final String VALUE_CONFIRMED = ":confirmed";
  public static final String VALUE_PRODUCT = ":product";
  public static final String VALUE_EMOJI = ":emoji";
  public static final String VALUE_MEME_EMOJI = ":memeEmoji";
  public static final String VALUE_CUTOFF = ":cutoff";
  public static final String VALUE_REFUNDED = ":refunded";
  public static final String VALUE_REJECTED = ":rejected";
  public static final String VALUE_PAID = ":paid";
  public static final String VALUE_PAID_AT = ":paidAt";
  public static final String VALUE_COMPLETED_AT = ":completedAt";
  public static final String VALUE_NOW = ":now";
  public static final String VALUE_SUB = ":sub";
  public static final String VALUE_IDEMPOTENCY_KEY = ":idem";
  public static final String VALUE_TARGET_ID = ":targetId";
  public static final String VALUE_ORDER_TYPE = ":orderType";
  public static final String VALUE_QUANTITY = ":qty";
  public static final String VALUE_PAYMENT_KEY = ":paymentKey";
  public static final String VALUE_PAYMENT_PROVIDER = ":paymentProvider";
  public static final String VALUE_PAYMENT_METHOD = ":paymentMethod";
  public static final String VALUE_AMOUNT = ":amount";
  public static final String VALUE_CURRENCY = ":currency";
  public static final String VALUE_RECIPIENT_NAME = ":rn";
  public static final String VALUE_RECIPIENT_PHONE = ":rp";
  public static final String VALUE_RECIPIENT_ADDRESS = ":ra";
  public static final String VALUE_SHIPPING_MEMO = ":sm";
  public static final String VALUE_ITEM_OWNER_SUB = ":itemOwnerSub";
  public static final String VALUE_ITEM_OWNER_NICKNAME = ":itemOwnerNickname";
  public static final String VALUE_ITEM_COVER_IMAGE_KEY = ":itemCoverImageKey";
  public static final String VALUE_ITEM_NAME = ":itemName";
  public static final String VALUE_ITEM_DESCRIPTION = ":itemDescription";
  public static final String VALUE_PRICE = ":price";
  public static final String VALUE_TOTAL_PRICE = ":totalPrice";
  public static final String VALUE_CANCEL = ":cancel";
  public static final String VALUE_REASON = ":reason";
  public static final String VALUE_REASON_CODE = ":reasonCode";
  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_PUBLISHED = ":published";
  public static final String VALUE_PROCESSING = ":proc";
  public static final String VALUE_DONE = ":done";
  public static final String VALUE_FAILED = ":failed";
  public static final String VALUE_ERROR = ":err";
  public static final String VALUE_REFUNDING = ":refunding";
  public static final String VALUE_FULFILLMENT_REQUESTED = ":requested";
  public static final String VALUE_SHIPPING = ":shipping";
  public static final String VALUE_CANCEL_CODE = ":cancelCode";
  public static final String VALUE_FALSE = ":false";
  public static final String VALUE_ORDERED_SUB = ":orderedSub";
  public static final String VALUE_VALUE_PREFIX = ":value";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_DELETED_AT = ":deletedAt";
  public static final String VALUE_FLAG = ":flag";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_EXPECTED_FLAG = ":expectedFlag";
  public static final String VALUE_EXPECTED_VER = ":expectedVer";
  public static final String VALUE_INITIAL_VER = ":initialVer";
  public static final String VALUE_VER_INCREMENT = ":verIncrement";

  // Shared DynamoDB request vocabulary for the Order bounded context.
  public static final String VALUE_CLOSED =
      ":closed";
  public static final String VALUE_YES =
      ":yes";
  public static final String VALUE_HELD =
      ":held";
  public static final String VALUE_NEXT =
      ":next";
  public static final String VALUE_ONE =
      ":one";
  public static final String VALUE_TTL =
      ":ttl";
  public static final String NAME_NEXT =
      "#next";
  public static final String VALUE_ZERO =
      ":zero";
  public static final String NAME_PREVIOUS =
      "#previous";
  public static final String NAME_COUNT =
      "#count";
  public static final String NAME_KIND =
      "#kind";
  public static final String VALUE_LIMIT =
      ":limit";
  public static final String VALUE_KIND =
      ":kind";
  public static final String NAME_TTL =
      "#ttl";
  public static final String VALUE_KEY =
      ":key";
  public static final String VALUE_CONSUMED =
      ":consumed";
  public static final String VALUE_CONFIRMING =
      ":confirming";
  public static final String VALUE_PROVIDER =
      ":provider";
  public static final String NAME_SOURCE_COUNT =
      "#sourceCount";
  public static final String NAME_CONFIRMED_COUNT =
      "#confirmedCount";
  public static final String NAME_REFUNDING_COUNT =
      "#refundingCount";
  public static final String NAME_REFUNDED_COUNT =
      "#refundedCount";
  public static final String VALUE_MINUS_ONE =
      ":minusOne";
  public static final String VALUE_CURRENT_ORDER_ID =
      ":currentOrderId";
  public static final String VALUE_PAID_UNTIL =
      ":paidUntil";
  public static final String VALUE_HISTORY_PREFIX =
      ":historyPrefix";
  public static final String VALUE_ORDER_HISTORY_SUMMARY_PREFIX =
      ":orderHistorySummaryPrefix";
  public static final String VALUE_ORDER_SUMMARY_PREFIX =
      ":orderSummaryPrefix";
  public static final String VALUE_PRODUCT_ID =
      ":productId";
  public static final String VALUE_SUCCESS =
      ":success";
  public static final String VALUE_QUEUED =
      ":queued";
  public static final String NAME_RESULT =
      "#result";
  public static final String VALUE_SUBMITTING =
      ":submitting";
  public static final String NAME_FROM_COUNT =
      "#fromCount";

  // Shared DynamoDB request vocabulary for the Order bounded context.

}
