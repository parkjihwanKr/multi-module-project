package com.memecommerce.order.adapters.lambda.event.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.contract.usecase.sqs.message.OrderOutboxConsumeRequestMessage;
import com.memecommerce.order.contract.usecase.sqs.request.ConsumeOrderOutboxRequest;
import com.memecommerce.platform.json.Jsons;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class OrderOutboxConsumeConverter {
  private OrderOutboxConsumeConverter() {}

  public static ConsumeOrderOutboxRequest toRequest(SQSEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return new ConsumeOrderOutboxRequest(List.of());

    List<OrderOutboxConsumeRequestMessage> out = new ArrayList<>(event.getRecords().size());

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

      out.add(new OrderOutboxConsumeRequestMessage(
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
