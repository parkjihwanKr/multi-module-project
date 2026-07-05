package com.memecommer.promotion.adapters.lambda.consumer.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.platform.json.Jsons;
import com.memecommerce.promotion.port.consumer.event.usecase.command.ConsumePromotionOutboxCommand;
import com.memecommerce.promotion.port.consumer.event.usecase.message.PromotionOutboxConsumeCommandMessage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PromotionOutboxConsumeConverter {
  private PromotionOutboxConsumeConverter() {}

  public static ConsumePromotionOutboxCommand toCommand(SQSEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return new ConsumePromotionOutboxCommand(List.of());

    List<PromotionOutboxConsumeCommandMessage> out = new ArrayList<>(event.getRecords().size());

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

      out.add(new PromotionOutboxConsumeCommandMessage(
          m.getMessageId(),
          m.getReceiptHandle(),
          body,
          envelope
      ));
    }

    return new ConsumePromotionOutboxCommand(out);
  }
  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
