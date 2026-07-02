package com.memecommerce.memeemoji.entitlement.adapters.lambda.stream.event.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.memeemoji.entitlement.port.stream.event.usecase.message.MemeEmojiEntitlementOutboxStreamMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class MemeEmojiEntitlementOutboxStreamConverter {
  private static final String FIELD_ID = "id";
  private static final String FIELD_TYPE = "type";
  private static final String FIELD_STATUS = "status";
  private static final String FIELD_ORDER_ID = "orderId";
  private static final String FIELD_MEME_EMOJI_PACK_ID = "emojiPackId";
  private static final String FIELD_PAYMENT_ID = "paymentId";
  private static final String FIELD_USER_SUB = "userSub";
  private static final String FIELD_PURCHASE_IDEMPOTENCY_KEY = "purchaseIdempotencyKey";
  private static final String FIELD_PAYLOAD = "payload";
  private static final String FIELD_CREATED_AT = "createdAt";

  private MemeEmojiEntitlementOutboxStreamConverter() {}

  public static List<MemeEmojiEntitlementOutboxStreamMessage> toMessages(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return List.of();
    }

    List<MemeEmojiEntitlementOutboxStreamMessage> messages = new ArrayList<>();
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      MemeEmojiEntitlementOutboxStreamMessage message = toMessage(record);
      if (message != null) {
        messages.add(message);
      }
    }
    return messages;
  }

  private static MemeEmojiEntitlementOutboxStreamMessage toMessage(DynamodbEvent.DynamodbStreamRecord record) {
    Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> image =
        record == null || record.getDynamodb() == null ? null : record.getDynamodb().getNewImage();
    if (image == null || image.isEmpty()) {
      return null;
    }
    return new MemeEmojiEntitlementOutboxStreamMessage(
        stringValue(image, FIELD_ID),
        stringValue(image, FIELD_TYPE),
        stringValue(image, FIELD_STATUS),
        stringValue(image, FIELD_ORDER_ID),
        stringValue(image, FIELD_MEME_EMOJI_PACK_ID),
        stringValue(image, FIELD_PAYMENT_ID),
        stringValue(image, FIELD_USER_SUB),
        stringValue(image, FIELD_PURCHASE_IDEMPOTENCY_KEY),
        stringValue(image, FIELD_PAYLOAD),
        longValue(image, FIELD_CREATED_AT));
  }

  private static String stringValue(
      Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item,
      String fieldName) {
    var value = item.get(fieldName);
    return value == null ? null : value.getS();
  }

  private static Long longValue(
      Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item,
      String fieldName) {
    var value = item.get(fieldName);
    if (value == null || value.getN() == null || value.getN().isBlank()) {
      return null;
    }
    return Long.parseLong(value.getN());
  }

}
