package com.memecommer.promotion.adapters.lambda.stream.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.platform.json.Jsons;
import com.memecommerce.promotion.port.stream.event.usecase.command.PublishPromotionOutboxToQueueCommand;
import com.memecommerce.promotion.port.stream.event.usecase.record.PromotionOutboxStreamRecord;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PromotionOutboxStreamCommandConverter {
  private PromotionOutboxStreamCommandConverter() {}

  public static PublishPromotionOutboxToQueueCommand toCommand(DynamodbEvent event) {
    List<Map<String, AttributeValue>> images = extractInsertNewImages(event);

    List<PromotionOutboxStreamRecord> out = new ArrayList<>();
    for (Map<String, AttributeValue> img : images) {
      String id = s(img, "id");
      String orderId = s(img, "orderId");
      String promotionId = s(img, "promotionId");
      if (promotionId == null || promotionId.isBlank()) {
        promotionId = s(img, "targetId");
      }
      String type = s(img, "type");
      String status = s(img, "status");
      String nextStatus = s(img, "nextStatus");
      Long createdAt = nLong(img, "createdAt");

      Map<String, Object> payload =
          toPayloadMap(img, id, orderId, promotionId, type, status, nextStatus);

      out.add(new PromotionOutboxStreamRecord(id, promotionId, type, status, payload, createdAt));
    }
    return new PublishPromotionOutboxToQueueCommand(out);
  }

  private static Map<String, Object> toPayloadMap(
      Map<String, AttributeValue> img,
      String id,
      String orderId,
      String promotionId,
      String type,
      String status,
      String nextStatus) {
    AttributeValue payloadValue = img.get("payload");

    if (payloadValue != null && payloadValue.getM() != null && !payloadValue.getM().isEmpty()) {
      return mergeTopLevelFields(
          avMapToObjectMap(payloadValue.getM()),
          id,
          orderId,
          promotionId,
          type,
          status,
          nextStatus);
    }

    if (payloadValue != null && payloadValue.getS() != null && !payloadValue.getS().isBlank()) {
      Map<String, Object> parsed = Jsons.parseObjectOrNull(payloadValue.getS());
      if (parsed != null) {
        return mergeTopLevelFields(parsed, id, orderId, promotionId, type, status, nextStatus);
      }

      Map<String, Object> fallback =
          new LinkedHashMap<>(basePayload(id, orderId, promotionId, type, status, nextStatus));
      putIfNotBlank(fallback, "nextStatus", nextStatus);
      fallback.put("rawPayload", payloadValue.getS());
      return fallback;
    }

    return basePayload(id, orderId, promotionId, type, status, nextStatus);
  }

  private static Map<String, Object> mergeTopLevelFields(
      Map<String, Object> payload,
      String id,
      String orderId,
      String promotionId,
      String type,
      String status,
      String nextStatus) {
    Map<String, Object> merged =
        new LinkedHashMap<>(basePayload(id, orderId, promotionId, type, status, nextStatus));
    if (payload != null) {
      merged.putAll(payload);
    }
    return merged;
  }

  private static Map<String, Object> basePayload(
      String id,
      String orderId,
      String promotionId,
      String type,
      String status,
      String nextStatus) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", id);
    payload.put("orderId", orderId);
    payload.put("promotionId", promotionId);
    payload.put("type", type);
    payload.put("status", status);
    putIfNotBlank(payload, "nextStatus", nextStatus);
    return payload;
  }

  private static List<Map<String, AttributeValue>> extractInsertNewImages(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return Collections.emptyList();
    }

    List<Map<String, AttributeValue>> out = new ArrayList<>();
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      if (record == null || record.getEventName() == null) {
        continue;
      }
      if (!"INSERT".equals(record.getEventName())) {
        continue;
      }
      if (record.getDynamodb() == null || record.getDynamodb().getNewImage() == null) {
        continue;
      }
      out.add(record.getDynamodb().getNewImage());
    }
    return out;
  }

  private static String s(Map<String, AttributeValue> item, String key) {
    if (item == null) {
      return null;
    }
    AttributeValue value = item.get(key);
    return value == null ? null : value.getS();
  }

  private static Long nLong(Map<String, AttributeValue> item, String key) {
    if (item == null) {
      return null;
    }
    AttributeValue value = item.get(key);
    if (value == null || value.getN() == null) {
      return null;
    }
    try {
      return Long.parseLong(value.getN());
    } catch (RuntimeException ignored) {
      return null;
    }
  }

  private static Map<String, Object> avMapToObjectMap(Map<String, AttributeValue> values) {
    if (values == null || values.isEmpty()) {
      return Map.of();
    }
    Map<String, Object> out = new LinkedHashMap<>();
    for (Map.Entry<String, AttributeValue> entry : values.entrySet()) {
      out.put(entry.getKey(), avToObject(entry.getValue()));
    }
    return out;
  }

  private static Object avToObject(AttributeValue value) {
    if (value == null) {
      return null;
    }
    if (value.getS() != null) {
      return value.getS();
    }
    if (value.getN() != null) {
      return parseNumberBestEffort(value.getN());
    }
    if (value.getBOOL() != null) {
      return value.getBOOL();
    }
    if (Boolean.TRUE.equals(value.getNULL())) {
      return null;
    }
    if (value.getM() != null && !value.getM().isEmpty()) {
      return avMapToObjectMap(value.getM());
    }
    if (value.getL() != null && !value.getL().isEmpty()) {
      List<Object> out = new ArrayList<>(value.getL().size());
      for (AttributeValue child : value.getL()) {
        out.add(avToObject(child));
      }
      return out;
    }
    return null;
  }

  private static Object parseNumberBestEffort(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    try {
      if (value.contains(".") || value.contains("e") || value.contains("E")) {
        return Double.parseDouble(value);
      }
      return Long.parseLong(value);
    } catch (RuntimeException ignored) {
      return value;
    }
  }

  private static void putIfNotBlank(Map<String, Object> payload, String key, String value) {
    if (value != null && !value.isBlank()) {
      payload.put(key, value);
    }
  }
}
