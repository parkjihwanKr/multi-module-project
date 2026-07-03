package com.memecommerce.order.adapters.lambda.event.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.port.consumer.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.platform.json.Jsons;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class OrderOutboxConsumeConverter {
  private OrderOutboxConsumeConverter() {}

  public static ConsumeOrderOutboxCommand toCommand(SQSEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return new ConsumeOrderOutboxCommand(List.of());

    List<OrderOutboxConsumeCommandMessage> out = new ArrayList<>(event.getRecords().size());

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

      out.add(new OrderOutboxConsumeCommandMessage(
          m.getMessageId(),
          m.getReceiptHandle(),
          body,
          envelope
      ));
    }

    return new ConsumeOrderOutboxCommand(out);
  }
  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
