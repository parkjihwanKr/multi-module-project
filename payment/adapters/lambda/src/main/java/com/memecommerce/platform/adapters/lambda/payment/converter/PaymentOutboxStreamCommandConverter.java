package com.memecommerce.platform.adapters.lambda.payment.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PaymentOutboxStreamCommandConverter {

  private PaymentOutboxStreamCommandConverter() {}

  /**
   * DDB Streams 이벤트에서 outbox id 목록만 추출해 ProcessorService로 넘긴다.
   *
   * <p>권장: INSERT / MODIFY 만 처리 (REMOVE는 무시)</p>
   */
  public static PublishPaymentOutboxToQueueCommand toCommand(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return PublishPaymentOutboxToQueueCommand.empty();

    List<String> outboxIds = new ArrayList<>();

    for (DynamodbEvent.DynamodbStreamRecord r : event.getRecords()) {
      if (r == null || r.getEventName() == null) continue;

      // INSERT / MODIFY만 처리
      String eventName = r.getEventName();
      if (!"INSERT".equals(eventName) && !"MODIFY".equals(eventName)) continue;

      if (r.getDynamodb() == null || r.getDynamodb().getNewImage() == null) continue;

      Map<String, AttributeValue> img = r.getDynamodb().getNewImage();
      String outboxId = getS(img, "id");
      if (outboxId != null && !outboxId.isBlank()) outboxIds.add(outboxId);
    }

    if (outboxIds.isEmpty()) return PublishPaymentOutboxToQueueCommand.empty();
    return PublishPaymentOutboxToQueueCommand.of(outboxIds);
  }

  private static String getS(Map<String, AttributeValue> img, String key) {
    AttributeValue v = img.get(key);
    return v == null ? null : v.getS();
  }
}
