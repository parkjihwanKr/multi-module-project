package com.memecommerce.notification.infra.email.repository;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;
import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;
import com.memecommerce.notification.port.email.usecase.snapshot.EmailNotificationSnapshot;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

public final class NotificationEmailDdbAdapterV1 {
  private final DynamoDbClient client;
  private final String outboxTable;
  private final String deliveryTable;

  public NotificationEmailDdbAdapterV1(DynamoDbClient client, String outboxTable, String deliveryTable) {
    this.client = ValidationAssert.requireNonNull("client", client);
    this.outboxTable = ValidationAssert.requireNonBlank("outboxTable", outboxTable);
    this.deliveryTable = ValidationAssert.requireNonBlank("deliveryTable", deliveryTable);
  }

  public Optional<EmailDeliveryCommand> getPlan(ConsumeNotificationEmailRequest request) {
    Map<String, AttributeValue> item = get(deliveryTable, request.getNotificationId());
    return item.isEmpty() ? Optional.empty() : Optional.of(toPlan(item));
  }

  public EmailNotificationSnapshot getOutbox(ConsumeNotificationEmailRequest request) {
    Map<String, AttributeValue> item = get(outboxTable, request.getNotificationId());
    if (item.isEmpty()) throw new IllegalStateException("이메일 Outbox를 찾을 수 없습니다.");
    if (!"EMAIL".equals(s(item, "channel"))) {
      throw new IllegalArgumentException("이메일 채널의 Outbox만 처리할 수 있습니다.");
    }
    if (!"PENDING".equals(s(item, "status"))) {
      throw new IllegalStateException("준비 가능한 이메일 Outbox 상태가 아닙니다.");
    }
    Optional<Instant> scheduledAt = Optional.ofNullable(item.get("scheduledAt"))
        .map(v -> Instant.ofEpochMilli(Long.parseLong(v.n())));
    return EmailNotificationSnapshot.of(s(item, "id"), s(item, "channelTarget"),
        s(item, "title"), s(item, "message"), scheduledAt);
  }

  public EmailDeliveryCommand prepare(EmailDeliveryCommand plan, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put("id", AttributeValue.fromS(plan.getNotificationId()));
    item.put("scheduleName", AttributeValue.fromS(plan.getScheduleName()));
    item.put("sendAt", AttributeValue.fromN(Long.toString(plan.getSendAt().toEpochMilli())));
    item.put("fromAddress", AttributeValue.fromS(plan.getFromAddress()));
    item.put("toAddress", AttributeValue.fromS(plan.getToAddress()));
    item.put("subject", AttributeValue.fromS(plan.getSubject()));
    item.put("textBody", AttributeValue.fromS(plan.getTextBody()));
    item.put("status", AttributeValue.fromS("PENDING"));
    item.put("createdAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    item.put("updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    try {
      client.putItem(PutItemRequest.builder().tableName(deliveryTable).item(item)
          .conditionExpression("attribute_not_exists(id)").build());
      return plan;
    } catch (ConditionalCheckFailedException e) {
      return getPlan(ConsumeNotificationEmailRequest.of(plan.getNotificationId()))
          .orElseThrow(() -> new IllegalStateException("이메일 전달 계획을 다시 조회하지 못했습니다.", e));
    }
  }

  public void complete(EmailDeliveryCommand plan, String scheduleArn, Instant now) {
    ValidationAssert.requireNonBlank("scheduleArn", scheduleArn);
    Map<String, AttributeValue> values = Map.of(
        ":pending", AttributeValue.fromS("PENDING"),
        ":scheduled", AttributeValue.fromS("SCHEDULED"),
        ":arn", AttributeValue.fromS(scheduleArn),
        ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    Update delivery = Update.builder().tableName(deliveryTable).key(key(plan.getNotificationId()))
        .updateExpression("SET #status = :scheduled, scheduleArn = :arn, updatedAt = :now")
        .conditionExpression("attribute_exists(id) AND (#status = :pending OR (#status = :scheduled AND scheduleArn = :arn))")
        .expressionAttributeNames(Map.of("#status", "status")).expressionAttributeValues(values).build();
    Update outbox = Update.builder().tableName(outboxTable).key(key(plan.getNotificationId()))
        .updateExpression("SET #status = :done, emailScheduleArn = :arn, updatedAt = :now")
        .conditionExpression("attribute_exists(id) AND #channel = :email AND (#status = :pending OR #status = :done)")
        .expressionAttributeNames(Map.of("#status", "status", "#channel", "channel"))
        .expressionAttributeValues(Map.of(":done", AttributeValue.fromS("DONE"),
            ":pending", AttributeValue.fromS("PENDING"), ":email", AttributeValue.fromS("EMAIL"),
            ":arn", AttributeValue.fromS(scheduleArn), ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build();
    client.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(
        TransactWriteItem.builder().update(delivery).build(),
        TransactWriteItem.builder().update(outbox).build()).build());
  }

  private Map<String, AttributeValue> get(String table, String id) {
    return client.getItem(GetItemRequest.builder().tableName(table).key(key(id))
        .consistentRead(true).build()).item();
  }
  private static Map<String, AttributeValue> key(String id) {
    return Map.of("id", AttributeValue.fromS(id));
  }
  private static String s(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    if (value == null || value.s() == null || value.s().isBlank()) {
      throw new IllegalStateException("이메일 데이터의 " + field + " 값이 없습니다.");
    }
    return value.s();
  }
  private static EmailDeliveryCommand toPlan(Map<String, AttributeValue> item) {
    String status = s(item, "status");
    if (!"PENDING".equals(status) && !"SCHEDULED".equals(status)) {
      throw new IllegalStateException("알 수 없는 이메일 전달 계획 상태입니다.");
    }
    return EmailDeliveryCommand.of(s(item, "id"), s(item, "scheduleName"),
        Instant.ofEpochMilli(Long.parseLong(item.get("sendAt").n())),
        s(item, "fromAddress"), s(item, "toAddress"), s(item, "subject"),
        s(item, "textBody"), "SCHEDULED".equals(status));
  }
}

