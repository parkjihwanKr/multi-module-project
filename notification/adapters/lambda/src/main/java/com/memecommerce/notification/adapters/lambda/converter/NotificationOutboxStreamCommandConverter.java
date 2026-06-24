package com.memecommerce.notification.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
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
      // Stream publish는 "새 알림 생성"에만 사용한다.
      // 읽음 처리, soft delete 같은 MODIFY 이벤트는 app service가 직접 queue publish 한다.
      if (!"INSERT".equals(eventName)) continue;
      if (record.getDynamodb() == null || record.getDynamodb().getNewImage() == null) continue;

      Map<String, AttributeValue> image = record.getDynamodb().getNewImage();
      if (isDeleted(image)) continue;
      if (!NotificationStatus.PENDING.getValue().equalsIgnoreCase(getS(image, "status"))) continue;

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

  private static boolean isDeleted(Map<String, AttributeValue> image) {
    AttributeValue value = image.get("isDeleted");
    return value != null && Boolean.TRUE.equals(value.getBOOL());
  }
}
