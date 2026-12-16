package com.memecommerce.product.lambda.stream.event.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.product.port.stream.event.usecase.command.ProductStreamEventQueueMessage;
import com.memecommerce.product.port.stream.event.usecase.command.PublishProductStreamEventToQueueCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ProductStreamEventCommandConverter {
  private static final String TYPE_PRODUCT_OUTBOX = "PRODUCT_OUTBOX";
  private static final String FIELD_ID = "id";
  private static final String FIELD_EVENT_TYPE = "eventType";
  private static final String FIELD_PRODUCT_ID = "productId";
  private static final String FIELD_USER_SUB = "userSub";
  private static final String FIELD_PRODUCT_NAME = "productName";
  private static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  private static final String FIELD_CATALOG_OUTBOX_ID = "catalogOutboxId";
  private static final String FIELD_CATALOG_PAYLOAD = "catalogPayload";
  private static final String FIELD_STATUS = "status";
  private static final String STATUS_PENDING = "PENDING";

  private ProductStreamEventCommandConverter() {}

  public static PublishProductStreamEventToQueueCommand toCommand(DynamodbEvent event) {
    List<Map<String, AttributeValue>> newImages = extractInsertNewImages(event);
    if (newImages.isEmpty()) return PublishProductStreamEventToQueueCommand.empty();

    List<ProductStreamEventQueueMessage> messages = new ArrayList<>();
    for (Map<String, AttributeValue> newImage : newImages) {
      String outboxId = stringValue(newImage.get(FIELD_ID));
      String eventType = stringValue(newImage.get(FIELD_EVENT_TYPE));
      String productId = stringValue(newImage.get(FIELD_PRODUCT_ID));
      String userSub = stringValue(newImage.get(FIELD_USER_SUB));
      String productName = stringValue(newImage.get(FIELD_PRODUCT_NAME));
      String ownerNickname = stringValue(newImage.get(FIELD_OWNER_NICKNAME));
      String catalogOutboxId = stringValue(newImage.get(FIELD_CATALOG_OUTBOX_ID));
      String catalogPayloadJson = stringValue(newImage.get(FIELD_CATALOG_PAYLOAD));
      String status = stringValue(newImage.get(FIELD_STATUS));

      if (isBlank(outboxId)
          || isBlank(eventType)
          || isBlank(productId)
          || isBlank(userSub)
          || isBlank(productName)
          || isBlank(ownerNickname)
          || !STATUS_PENDING.equals(status)) {
        continue;
      }

      messages.add(
          ProductStreamEventQueueMessage.of(
              TYPE_PRODUCT_OUTBOX,
              eventType,
              outboxId,
              productId,
              userSub,
              productName,
              ownerNickname,
              catalogOutboxId,
              catalogPayloadJson));
    }

    return messages.isEmpty()
        ? PublishProductStreamEventToQueueCommand.empty()
        : PublishProductStreamEventToQueueCommand.of(messages);
  }

  private static String stringValue(AttributeValue attributeValue) {
    if (attributeValue == null || attributeValue.getS() == null) return null;
    return attributeValue.getS();
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private static List<Map<String, AttributeValue>> extractInsertNewImages(DynamodbEvent event) {
    if (event == null || event.getRecords() == null) return List.of();
    List<Map<String, AttributeValue>> images = new ArrayList<>();
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      if (record != null
          && "INSERT".equals(record.getEventName())
          && record.getDynamodb() != null
          && record.getDynamodb().getNewImage() != null) {
        images.add(record.getDynamodb().getNewImage());
      }
    }
    return images;
  }
}
