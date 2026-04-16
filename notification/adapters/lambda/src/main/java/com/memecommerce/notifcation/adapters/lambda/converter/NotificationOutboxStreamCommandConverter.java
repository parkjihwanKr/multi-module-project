package com.memecommerce.notifcation.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.notifcation.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NotificationOutboxStreamCommandConverter {

  private NotificationOutboxStreamCommandConverter() {}

  public static PublishNotificationOutboxToQueueCommand toCommand(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return PublishNotificationOutboxToQueueCommand.empty();
    }

    List<String> notificationIds = new ArrayList<>();

    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      if (record == null || record.getEventName() == null) continue;

      String eventName = record.getEventName();
      if (!"INSERT".equals(eventName) && !"MODIFY".equals(eventName)) continue;
      if (record.getDynamodb() == null || record.getDynamodb().getNewImage() == null) continue;

      Map<String, AttributeValue> image = record.getDynamodb().getNewImage();
      String notificationId = getS(image, "id");
      if (notificationId != null && !notificationId.isBlank()) {
        notificationIds.add(notificationId);
      }
    }

    return notificationIds.isEmpty()
        ? PublishNotificationOutboxToQueueCommand.empty()
        : PublishNotificationOutboxToQueueCommand.of(notificationIds);
  }

  private static String getS(Map<String, AttributeValue> image, String key) {
    AttributeValue value = image.get(key);
    return value == null ? null : value.getS();
  }
}
