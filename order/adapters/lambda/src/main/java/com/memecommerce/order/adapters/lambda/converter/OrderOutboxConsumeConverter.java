package com.memecommerce.order.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.platform.core.json.Jsons;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 
 *
 * 
 * 
 */
public final class OrderOutboxConsumeConverter {
  private OrderOutboxConsumeConverter() {}

  public static ConsumeOrderOutboxRequest toCommand(SQSEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return new ConsumeOrderOutboxRequest(List.of());

    List<OrderOutboxConsumeMessage> out = new ArrayList<>(event.getRecords().size());

    for (SQSEvent.SQSMessage m : event.getRecords()) {
      if (m == null) continue;

      String body = m.getBody();
      if (isBlank(body)) continue;

      Map<String, Object> envelope = Jsons.parseObjectOrNull(body);
      if (envelope == null) {
        // 
        envelope = new LinkedHashMap<>();
        envelope.put("rawBody", body);
      }

      out.add(new OrderOutboxConsumeMessage(
          m.getMessageId(),
          m.getReceiptHandle(),
          body,
          envelope
      ));
    }

    return new ConsumeOrderOutboxRequest(out);
  }
  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
