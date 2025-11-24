package com.memecommerce.infra.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.service.OrderQueueServiceV1;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SqsException;

@RequiredArgsConstructor
public class OrderQueueServiceImplV1 implements OrderQueueServiceV1 {

  private final SqsClient sqs;
  private final String queueUrl;
  private final ObjectMapper om;

  @Override
  public void publishOrderPaid(Order order) {
    if (order == null) {
      throw new IllegalArgumentException("order must not be null");
    }

    if (order.getStatus() != OrderStatus.PAID) {
      throw new IllegalStateException(
          "ORDER_PAID 이벤트는 PAID 상태에서만 발행 가능합니다. current=" + order.getStatus());
    }

    ObjectNode payload = om.createObjectNode();
    payload.put("eventType", "ORDER_PAID");
    payload.put("orderId", order.getId());
    payload.put("status", order.getStatus().getCode());
    payload.put("productId", order.getProductId());
    payload.put("totalPrice", order.getTotalPrice());
    payload.put("price", order.getPrice());
    payload.put("paidAt", toIso(order.getPaidAt()));
    payload.put("createdAt", toIso(order.getCreatedAt()));
    payload.put("updatedAt", toIso(order.getUpdatedAt()));

    String body;
    try {
      body = om.writeValueAsString(payload);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Failed to serialize ORDER_PAID message", e);
    }

    SendMessageRequest.Builder builder = SendMessageRequest.builder()
        .queueUrl(queueUrl)
        .messageBody(body);

    if (queueUrl.endsWith(".fifo")) {
      String groupId = Optional.ofNullable(order.getId()).orElse("order-group");
      builder
          .messageGroupId(groupId)
          .messageDeduplicationId(order.getId());
    }

    try {
      sqs.sendMessage(builder.build());
    } catch (SqsException e) {
      throw new IllegalStateException(
          "Failed to publish ORDER_PAID message to SQS. orderId=" + order.getId(), e);
    }
  }

  private static String toIso(Instant t) {
    return t != null ? t.toString() : null;
  }
}
