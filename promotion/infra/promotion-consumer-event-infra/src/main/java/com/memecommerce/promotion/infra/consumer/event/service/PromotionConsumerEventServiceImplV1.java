package com.memecommerce.promotion.infra.consumer.event.service;

import com.memecommerce.promotion.infra.consumer.event.adapter.PromotionConsumerEventDdbAdapterV1;
import com.memecommerce.platform.json.Jsons;
import com.memecommerce.promotion.infra.ddb.schema.PromotionOutboxDdbSchema;
import com.memecommerce.promotion.port.consumer.event.service.PromotionConsumerEventServiceV1;
import com.memecommerce.promotion.port.consumer.event.usecase.command.ConsumePromotionOutboxCommand;
import com.memecommerce.promotion.port.consumer.event.usecase.message.PromotionOutboxConsumeCommandMessage;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionConsumerEventServiceImplV1 implements PromotionConsumerEventServiceV1 {

  private final Clock clock;
  private final PromotionConsumerEventDdbAdapterV1 adapter;

  @Override
  public void consume(ConsumePromotionOutboxCommand command) {
    if (command == null || command.messages() == null || command.messages().isEmpty()) {
      return;
    }

    for (PromotionOutboxConsumeCommandMessage message : command.messages()) {
      Map<String, Object> payload = normalizePayload(message.envelope());
      String outboxId = requireNonBlank("id", stringValue(payload, "id"));
      String type = requireNonBlank("type", stringValue(payload, "type"));

      if (!adapter.tryMarkOutboxProcessing(outboxId, now())) {
        continue;
      }

      try {
        if (PromotionOutboxDdbSchema.TYPE_PAYMENT_CONFIRMED.equals(type)) {
          adapter.markPromotionStatus(
              requireNonBlank("promotionId", promotionId(payload)),
              requireNonBlank("nextStatus", stringValue(payload, "nextStatus")),
              now());
          adapter.markOutboxDone(outboxId, now());
          continue;
        }
        throw new IllegalArgumentException("Unsupported promotion outbox type: " + type);
      } catch (RuntimeException ex) {
        adapter.markOutboxFailed(outboxId, errorMessage(ex), now());
        throw ex;
      }
    }
  }

  private Map<String, Object> normalizePayload(Map<String, Object> envelope) {
    if (envelope == null) {
      return Map.of();
    }

    Map<String, Object> payload = envelope;
    Object rawPayload = envelope.get("payload");
    if (rawPayload instanceof String payloadJson && !payloadJson.isBlank()) {
      Map<String, Object> parsed = Jsons.parseObjectOrNull(payloadJson);
      payload = new HashMap<>(envelope);
      if (parsed != null) {
        payload.putAll(parsed);
      }
      return payload;
    }

    if (rawPayload instanceof Map<?, ?> payloadMap) {
      payload = new HashMap<>(envelope);
      for (Map.Entry<?, ?> entry : payloadMap.entrySet()) {
        if (entry.getKey() != null) {
          payload.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
    }

    return payload;
  }

  private String promotionId(Map<String, Object> payload) {
    String promotionId = stringValue(payload, "promotionId");
    if (promotionId != null && !promotionId.isBlank()) {
      return promotionId;
    }
    return stringValue(payload, "targetId");
  }

  private String stringValue(Map<String, Object> payload, String key) {
    Object value = payload.get(key);
    if (value == null) {
      return null;
    }
    String normalized = String.valueOf(value);
    return normalized.isBlank() ? null : normalized;
  }

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  private Instant now() {
    return Instant.now(clock);
  }

  private String errorMessage(RuntimeException ex) {
    String message = ex.getMessage();
    return ex.getClass().getSimpleName()
        + (message == null || message.isBlank() ? "" : ": " + message);
  }
}
