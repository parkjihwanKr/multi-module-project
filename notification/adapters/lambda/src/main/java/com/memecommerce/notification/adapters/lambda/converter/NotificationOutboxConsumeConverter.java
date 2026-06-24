package com.memecommerce.notification.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.notification.port.usecase.outbox.NotificationOutboxActionType;
import com.memecommerce.notification.port.usecase.sqs.event.NotificationOutboxQueueMessage;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import java.util.Map;

public final class NotificationOutboxConsumeConverter {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private NotificationOutboxConsumeConverter() {}

  public static NotificationOutboxQueueMessage toMessage(SQSEvent.SQSMessage record) {
    if (record == null || record.getBody() == null || record.getBody().isBlank()) {
      throw new IllegalArgumentException("SQS message body is required");
    }

    try {
      Map<String, Object> body = MAPPER.readValue(record.getBody(), MAP_TYPE);
      String notificationId = stringValue(body.get("notificationId"));
      NotificationOutboxActionType actionType =
          NotificationOutboxActionType.from(stringValue(body.get("actionType")));
      return NotificationOutboxQueueMessage.of(notificationId, actionType);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse notification outbox message", e);
    }
  }

  private static String stringValue(Object value) {
    return value == null ? null : String.valueOf(value);
  }
}
