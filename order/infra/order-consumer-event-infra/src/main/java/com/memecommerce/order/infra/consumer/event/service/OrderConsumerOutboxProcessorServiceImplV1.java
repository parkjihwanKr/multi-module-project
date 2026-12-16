package com.memecommerce.order.infra.consumer.event.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.consumer.event.repository.OrderConsumerEventDdbAdapterV1;
import com.memecommerce.order.infra.ddb.mapper.OrderMapAttr;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerOutboxProcessorServiceV1;
import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderConsumerOutboxProcessorServiceImplV1
    implements OrderConsumerOutboxProcessorServiceV1 {
  private static final TypeReference<Map<String, Object>> MAP_REF = new TypeReference<>() {};

  private final Clock clock;
  private final ObjectMapper objectMapper;
  private final OrderConsumerEventDdbAdapterV1 adapter;

  @Override
  public ConsumeOrderOutboxMessageResult convertToMessageResult(
      OrderOutboxConsumeCommandMessage message) {
    if (message == null) {
      throw OrderCustomException.invalidArgument("message is required");
    }

    Map<String, Object> payload = normalizePayload(message.envelope());
    String outboxId = requireNonBlank("id", OrderMapAttr.s(payload, "id"));
    String orderId = requireNonBlank("orderId", OrderMapAttr.s(payload, "orderId"));
    String type = requireNonBlank("type", OrderMapAttr.s(payload, "type"));

    return ConsumeOrderOutboxMessageResult.builder()
        .outboxId(outboxId)
        .orderId(orderId)
        .orderType(OrderMapAttr.s(payload, "orderType"))
        .targetType(OrderMapAttr.s(payload, "targetType"))
        .targetId(targetId(payload))
        .type(type)
        .nextStatus(OrderMapAttr.s(payload, "nextStatus"))
        .idempotencyKey(OrderMapAttr.s(payload, "idempotencyKey"))
        .orderedSub(OrderMapAttr.s(payload, "orderedSub"))
        .reasonCode(OrderMapAttr.s(payload, "reasonCode"))
        .reservedQty(readQuantity(payload))
        .amount(readAmount(payload))
        .currency(OrderMapAttr.s(payload, "currency"))
        .itemName(OrderMapAttr.s(payload, "itemName"))
        .itemCoverImageKey(OrderMapAttr.s(payload, "itemCoverImageKey"))
        .inventoryAction(OrderMapAttr.s(payload, "inventoryAction"))
        .appliedDelta(OrderMapAttr.lng(payload, "appliedDelta"))
        .invRollbackFailed(OrderMapAttr.bool(payload, "invRollbackFailed"))
        .holdRollbackFailed(OrderMapAttr.bool(payload, "holdRollbackFailed"))
        .build();
  }

  @Override
  public boolean tryMarkProcessing(String outboxId) {
    return adapter.tryMarkOutboxProcessing(outboxId, now());
  }

  @Override
  public void markExpiryDone(String outboxId) {
    adapter.markExpiryDone(outboxId, now());
  }

  @Override
  public void expireLineOrder(String orderId) {
    adapter.expireLineOrder(orderId, now());
  }

  @Override
  public void markDone(String outboxId) {
    adapter.markOutboxDone(outboxId, now());
  }

  @Override
  public void markFailed(String outboxId, String reason) {
    adapter.markOutboxFailed(outboxId, reason, now());
  }

  @Override
  public void markStatusIfAwaitingPayment(String orderId, String nextStatus) {
    adapter.markStatusIfAwaitingPayment(orderId, nextStatus);
  }

  public void createPaymentPendingOrder(ConsumeOrderOutboxMessageResult messageResult) {
    adapter.createPaymentPendingOrder(messageResult, now());
  }

  private Map<String, Object> normalizePayload(Map<String, Object> envelope) {
    if (envelope == null) {
      return Map.of();
    }

    Map<String, Object> payload = envelope;
    Object rawPayload = envelope.get("payload");
    try {
      if (rawPayload instanceof String payloadJson && !payloadJson.isBlank()) {
        Map<String, Object> inner = objectMapper.readValue(payloadJson, MAP_REF);
        payload = new HashMap<>(envelope);
        if (inner != null) {
          payload.putAll(inner);
        }
      } else if (rawPayload instanceof Map<?, ?> payloadMap) {
        payload = new HashMap<>(envelope);
        for (Map.Entry<?, ?> entry : payloadMap.entrySet()) {
          if (entry.getKey() != null) {
            payload.put(String.valueOf(entry.getKey()), entry.getValue());
          }
        }
      }
    } catch (Exception e) {
      throw OrderCustomException.invalidArgument("Failed to parse payload JSON", e);
    }
    return payload;
  }

  private Long readQuantity(Map<String, Object> payload) {
    long reservedQty = OrderMapAttr.lng(payload, "reservedQty");
    if (reservedQty > 0L) return reservedQty;
    long qty = OrderMapAttr.lng(payload, "qty");
    if (qty > 0L) return qty;
    long quantity = OrderMapAttr.lng(payload, "quantity");
    if (quantity > 0L) return quantity;
    long productQty = OrderMapAttr.lng(payload, "productQty");
    return productQty > 0L ? productQty : null;
  }

  private Long readAmount(Map<String, Object> payload) {
    long amount = OrderMapAttr.lng(payload, "amount");
    return amount > 0L ? amount : null;
  }

  private String targetId(Map<String, Object> payload) {
    String targetId = OrderMapAttr.s(payload, "targetId");
    if (!OrderMapAttr.isBlank(targetId)) {
      return targetId;
    }
    return OrderMapAttr.s(payload, "productId");
  }

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw OrderCustomException.invalidArgument(fieldName + " must not be blank");
    }
    return value;
  }

  private Instant now() {
    return Instant.now(clock);
  }
}
