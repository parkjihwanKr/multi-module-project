package com.memecommerce.order.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxStreamRecord;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.platform.adapters.lambda.ddb.DdbAttr;
import com.memecommerce.platform.adapters.core.json.Jsons;
import com.memecommerce.platform.adapters.lambda.ddb.DdbAvConverter;
import com.memecommerce.platform.adapters.lambda.ddb.DdbStreamInsertMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
      String productId = DdbAttr.s(img, "productId");
      String type = DdbAttr.s(img, "type");
      String status = DdbAttr.s(img, "status");
      Long createdAt = DdbAttr.nLong(img, "createdAt");

      Map<String, Object> payload = toPayloadMap(img, id, orderId, productId, type, status);

      out.add(new OrderOutboxStreamRecord(id, orderId, type, status, payload, createdAt));
    }
    return new PublishOrderOutboxToQueueCommand(out);
  }

  private static Map<String, Object> toPayloadMap(
      Map<String, AttributeValue> img,
      String id, String orderId, String productId, String type, String status
  ) {
    AttributeValue p = img.get("payload");

    // 1) payload가 DynamoDB Map인 경우
    if (p != null && p.getM() != null && !p.getM().isEmpty()) {
      return mergeTopLevelFields(
          DdbAvConverter.avMapToObjectMap(p.getM()), id, orderId, productId, type, status);
    }

    // 2) payload가 JSON string인 경우
    if (p != null && p.getS() != null && !p.getS().isBlank()) {
      Map<String, Object> parsed = Jsons.parseObjectOrNull(p.getS());
      if (parsed != null) {
        return mergeTopLevelFields(parsed, id, orderId, productId, type, status);
      }

      // 파싱 실패 fallback
      Map<String, Object> fallback =
          new LinkedHashMap<>(basePayload(id, orderId, productId, type, status));
      fallback.put("rawPayload", p.getS());
      return fallback;
    }

    // 3) payload가 없을 때 fallback (최소 페이로드)
    return basePayload(id, orderId, productId, type, status);
  }

  private static Map<String, Object> mergeTopLevelFields(
      Map<String, Object> payload,
      String id,
      String orderId,
      String productId,
      String type,
      String status
  ) {
    Map<String, Object> merged =
        new LinkedHashMap<>(basePayload(id, orderId, productId, type, status));
    if (payload != null) {
      merged.putAll(payload);
    }
    return merged;
  }

  private static Map<String, Object> basePayload(
      String id,
      String orderId,
      String productId,
      String type,
      String status
  ) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", id);
    payload.put("orderId", orderId);
    payload.put("productId", productId);
    payload.put("type", type);
    payload.put("status", status);
    return payload;
  }
}
