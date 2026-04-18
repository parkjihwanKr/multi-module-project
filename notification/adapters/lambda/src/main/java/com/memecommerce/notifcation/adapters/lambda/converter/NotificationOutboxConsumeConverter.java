package com.memecommerce.notifcation.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.notifcation.port.usecase.sqs.event.NotificationOutboxQueueMessage;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;

public final class NotificationOutboxConsumeConverter {

  private NotificationOutboxConsumeConverter() {}

  public static NotificationOutboxQueueMessage toMessage(SQSEvent.SQSMessage record) {
    if (record == null || record.getBody() == null || record.getBody().isBlank()) {
      throw new IllegalArgumentException("SQS message body is required");
    }

    try {
      return JsonMapperFactory.defaultMapper()
          .readValue(record.getBody(), NotificationOutboxQueueMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse notification outbox message", e);
    }
  }
}
