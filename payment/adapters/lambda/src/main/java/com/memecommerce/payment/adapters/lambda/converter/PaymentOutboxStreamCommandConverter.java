package com.memecommerce.payment.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PaymentOutboxStreamCommandConverter {

  private PaymentOutboxStreamCommandConverter() {}

  public static PublishPaymentOutboxToQueueCommand toCommand(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return PublishPaymentOutboxToQueueCommand.empty();
    }

    List<String> outboxIds = new ArrayList<>();

    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      if (record == null || record.getEventName() == null) {
        continue;
      }

      String eventName = record.getEventName();
      if (!"INSERT".equals(eventName) && !"MODIFY".equals(eventName)) {
        continue;
      }

      if (record.getDynamodb() == null || record.getDynamodb().getNewImage() == null) {
        continue;
      }

      Map<String, AttributeValue> image = record.getDynamodb().getNewImage();
      String outboxId = getS(image, "id");
      if (outboxId != null && !outboxId.isBlank()) {
        outboxIds.add(outboxId);
      }
    }

    if (outboxIds.isEmpty()) {
      return PublishPaymentOutboxToQueueCommand.empty();
    }
    return PublishPaymentOutboxToQueueCommand.of(outboxIds);
  }

  private static String getS(Map<String, AttributeValue> image, String key) {
    AttributeValue value = image.get(key);
    return value == null ? null : value.getS();
  }
}
