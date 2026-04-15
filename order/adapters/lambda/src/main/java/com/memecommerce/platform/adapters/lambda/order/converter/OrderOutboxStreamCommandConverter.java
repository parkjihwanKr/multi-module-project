package com.memecommerce.platform.adapters.lambda.order.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxStreamRecord;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.platform.adapters.lambda.ddb.DdbAttr;
import com.memecommerce.platform.adapters.core.json.Jsons;
import com.memecommerce.platform.adapters.lambda.ddb.DdbAvConverter;
import com.memecommerce.platform.adapters.lambda.ddb.DdbStreamInsertMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class OrderOutboxStreamCommandConverter {
  private OrderOutboxStreamCommandConverter() {}

  public static PublishOrderOutboxToQueueCommand toCommand(DynamodbEvent event) {
    List<Map<String, AttributeValue>> images = DdbStreamInsertMapper.extractInsertNewImages(event);

    List<OrderOutboxStreamRecord> out = new ArrayList<>();
    for (Map<String, AttributeValue> img : images) {
      String id = DdbAttr.s(img, "id");
      String orderId = DdbAttr.s(img, "orderId");
      String type = DdbAttr.s(img, "type");
      String status = DdbAttr.s(img, "status");
      Long createdAt = DdbAttr.nLong(img, "createdAt");

      Map<String, Object> payload = toPayloadMap(img, id, orderId, type, status);

      out.add(new OrderOutboxStreamRecord(id, orderId, type, status, payload, createdAt));
    }
    return new PublishOrderOutboxToQueueCommand(out);
  }

  private static Map<String, Object> toPayloadMap(
      Map<String, AttributeValue> img,
      String id, String orderId, String type, String status
  ) {
    AttributeValue p = img.get("payload");

    // 1) payload가 DynamoDB Map인 경우
    if (p != null && p.getM() != null && !p.getM().isEmpty()) {
      return DdbAvConverter.avMapToObjectMap(p.getM());
    }

    // 2) payload가 JSON string인 경우
    if (p != null && p.getS() != null && !p.getS().isBlank()) {
      Map<String, Object> parsed = Jsons.parseObjectOrNull(p.getS());
      if (parsed != null) return parsed;

      // 파싱 실패 fallback
      return Map.of(
          "id", id,
          "orderId", orderId,
          "type", type,
          "status", status,
          "rawPayload", p.getS()
      );
    }

    // 3) payload가 없을 때 fallback (최소 페이로드)
    return Map.of(
        "id", id,
        "orderId", orderId,
        "type", type,
        "status", status
    );
  }
}
