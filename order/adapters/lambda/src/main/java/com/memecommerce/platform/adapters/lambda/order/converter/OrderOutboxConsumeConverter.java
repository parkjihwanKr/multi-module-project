package com.memecommerce.platform.adapters.lambda.order.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.platform.adapters.core.json.Jsons;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SQSEvent(런타임 타입) -> 순수 Consume Command로 변환하는 Converter.
 *
 * - service/port는 SQSEvent를 모르도록 하기 위해 adapters에서만 사용
 * - body는 JSON(Map)으로 파싱 시도, 실패하면 rawBody를 보존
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
        // 파싱 실패해도 재시도 폭탄/원인 추적 위해 raw를 담아 내려보냄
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
