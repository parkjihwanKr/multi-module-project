package com.memecommerce.notification.infra.email.service;

import com.memecommerce.notification.port.email.service.PaymentNotificationOutboxServiceV1;
import com.memecommerce.notification.port.email.usecase.request.ConsumePaymentNotificationRequest;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

@RequiredArgsConstructor
public final class PaymentNotificationOutboxServiceImplV1 implements PaymentNotificationOutboxServiceV1 {
  private final DynamoDbClient client;
  private final String table;
  private final Clock clock;

  @Override
  public void createInApp(ConsumePaymentNotificationRequest request) { create(request, "IN_APP", request.getSub()); }
  @Override
  public void createEmail(ConsumePaymentNotificationRequest request, String email) { create(request, "EMAIL", email); }

  private void create(ConsumePaymentNotificationRequest request, String channel, String recipient) {
    String id = "NOTIFICATION_SEND#PAYMENT#" + request.getSourceEventId() + "#" + channel;
    String title = request.isRefund() ? "결제 취소 및 환불이 완료되었습니다." : "결제가 완료되었습니다.";
    String body = title + "\n주문 번호: " + request.getOrderId()
        + "\n" + (request.isRefund() ? "환불" : "결제") + " 금액: " + request.getAmount() + " " + request.getCurrency();
    Map<String, AttributeValue> item = new HashMap<>();
    Map.ofEntries(Map.entry("id", id), Map.entry("type", "NOTIFICATION_SEND"), Map.entry("status", "PENDING"),
        Map.entry("sourceEventId", request.getSourceEventId()), Map.entry("sourceDomain", "payment"),
        Map.entry("sourceAggregateType", "PAYMENT"), Map.entry("sourceAggregateId", request.getPaymentId()),
        Map.entry("eventType", request.getEventType()), Map.entry("category", "PAYMENT"),
        Map.entry("audienceType", "USER"), Map.entry("senderAudienceType", "SYSTEM"),
        Map.entry("channel", channel), Map.entry("severity", "NORMAL"), Map.entry("targetKey", request.getSub()),
        Map.entry("senderKey", "SYSTEM"), Map.entry("channelTarget", recipient), Map.entry("title", title),
        Map.entry("message", body), Map.entry("idempotencyKey", id)).forEach((k, v) -> item.put(k, AttributeValue.fromS(v)));
    item.put("retryCount", AttributeValue.fromN("0"));
    item.put("maxRetryCount", AttributeValue.fromN("5"));
    for (String field : new String[]{"occurredAt", "createdAt", "updatedAt"})
      item.put(field, AttributeValue.fromN(Long.toString(clock.millis())));
    try {
      client.putItem(PutItemRequest.builder().tableName(table).item(item)
          .conditionExpression("attribute_not_exists(id)").build());
    } catch (ConditionalCheckFailedException e) {
      // 1) 완료된 Outbox도 다시 PENDING으로 덮어쓰지 않는다.
      var existing = client.getItem(GetItemRequest.builder().tableName(table)
          .key(Map.of("id", AttributeValue.fromS(id))).consistentRead(true).build()).item();
      if (!AttributeValue.fromS(request.getSourceEventId()).equals(existing.get("sourceEventId"))
          || !AttributeValue.fromS(request.getSub()).equals(existing.get("targetKey"))
          || !AttributeValue.fromS(channel).equals(existing.get("channel"))) throw e;
    }
  }
}
