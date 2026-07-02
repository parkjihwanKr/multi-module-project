package com.memecommerce.order.adapters.lambda.event.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.order.contract.usecase.sqs.record.OrderOutboxStreamRequestRecord;
import com.memecommerce.order.contract.usecase.sqs.request.PublishOrderOutboxToQueueRequest;
import com.memecommerce.platform.json.Jsons;
import com.memecommerce.platform.lambda.ddb.DdbAttr;
import com.memecommerce.platform.lambda.ddb.DdbAvConverter;
import com.memecommerce.platform.lambda.ddb.DdbStreamInsertMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class OrderOutboxStreamCommandConverter {
  private OrderOutboxStreamCommandConverter() {}

  public static PublishOrderOutboxToQueueRequest toRequest(DynamodbEvent event) {
    List<Map<String, AttributeValue>> images = DdbStreamInsertMapper.extractInsertNewImages(event);

    List<OrderOutboxStreamRequestRecord> out = new ArrayList<>();
    for (Map<String, AttributeValue> img : images) {
      String id = DdbAttr.s(img, "id");
      String orderId = DdbAttr.s(img, "orderId");
      String targetId = DdbAttr.s(img, "targetId");
      if (targetId == null || targetId.isBlank()) {
        targetId = DdbAttr.s(img, "productId");
      }
      String type = DdbAttr.s(img, "type");
      String status = DdbAttr.s(img, "status");
      String nextStatus = DdbAttr.s(img, "nextStatus");
      Long createdAt = DdbAttr.nLong(img, "createdAt");

      Map<String, Object> payload = toPayloadMap(img, id, orderId, targetId, type, status, nextStatus);

      out.add(new OrderOutboxStreamRequestRecord(id, orderId, type, status, payload, createdAt));
    }
    return new PublishOrderOutboxToQueueRequest(out);
  }

  private static Map<String, Object> toPayloadMap(
      Map<String, AttributeValue> img,
      String id, String orderId, String targetId, String type, String status, String nextStatus
  ) {
    AttributeValue p = img.get("payload");

    // 
    if (p != null && p.getM() != null && !p.getM().isEmpty()) {
      return mergeTopLevelFields(
          DdbAvConverter.avMapToObjectMap(p.getM()), id, orderId, targetId, type, status, nextStatus);
    }

    // 
    if (p != null && p.getS() != null && !p.getS().isBlank()) {
      Map<String, Object> parsed = Jsons.parseObjectOrNull(p.getS());
      if (parsed != null) {
        return mergeTopLevelFields(parsed, id, orderId, targetId, type, status, nextStatus);
      }

      // 
      Map<String, Object> fallback =
          new LinkedHashMap<>(basePayload(id, orderId, targetId, type, status, nextStatus));
      putIfNotBlank(fallback, "nextStatus", nextStatus);
      fallback.put("rawPayload", p.getS());
      return fallback;
    }

    // 
    return basePayload(id, orderId, targetId, type, status, nextStatus);
  }

  private static Map<String, Object> mergeTopLevelFields(
      Map<String, Object> payload,
      String id,
      String orderId,
      String targetId,
      String type,
      String status,
      String nextStatus
  ) {
    Map<String, Object> merged =
        new LinkedHashMap<>(basePayload(id, orderId, targetId, type, status, nextStatus));
    if (payload != null) {
      merged.putAll(payload);
    }
    return merged;
  }

  private static Map<String, Object> basePayload(
      String id,
      String orderId,
      String targetId,
      String type,
      String status,
      String nextStatus
  ) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", id);
    payload.put("orderId", orderId);
    payload.put("targetId", targetId);
    payload.put("type", type);
    payload.put("status", status);
    putIfNotBlank(payload, "nextStatus", nextStatus);
    return payload;
  }

  private static void putIfNotBlank(Map<String, Object> payload, String key, String value) {
    if (value != null && !value.isBlank()) {
      payload.put(key, value);
    }
  }
}
