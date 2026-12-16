package com.memecommerce.promotion.infra.schedule.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.infra.schedule.validator.PromotionScheduleValidator;
import com.memecommerce.promotion.port.schedule.usecase.command.RecordPromotionPerformanceCommand;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

class PromotionScheduleDdbAdapterV1Test {
  private static final Instant NOW = Instant.parse("2026-09-19T00:00:00Z");

  @Test
  void recordStartPerformanceTransitionsComingSoonToActive() {
    AtomicReference<UpdateItemRequest> captured = new AtomicReference<>();
    PromotionScheduleDdbAdapterV1 repository = repository(captured, PromotionStatus.ACTIVE);

    repository.recordStartPerformance(command(), NOW);

    UpdateItemRequest request = captured.get();
    assertEquals(
        "attribute_exists(#id) AND #status = :scheduled AND attribute_not_exists(#capturedAt)",
        request.conditionExpression());
    assertEquals(
        "ACTIVE",
        request.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_ACTIVE).s());
    assertEquals(
        "COMING_SOON",
        request.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_COMING_SOON).s());
    assertEquals(
        "ACTIVE",
        PromotionStatus.from(
                request.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_ACTIVE).s())
            .getCode());
  }

  @Test
  void recordEndPerformanceTransitionsActiveToEnded() {
    AtomicReference<UpdateItemRequest> captured = new AtomicReference<>();
    PromotionScheduleDdbAdapterV1 repository = repository(captured, PromotionStatus.ENDED);

    repository.recordEndPerformance(command(), NOW);

    UpdateItemRequest request = captured.get();
    assertEquals(
        "attribute_exists(#id) AND #status = "
            + PromotionDdbExpressions.VALUE_ACTIVE
            + " AND attribute_not_exists(#capturedAt)",
        request.conditionExpression());
    assertEquals(
        "ACTIVE",
        request.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_ACTIVE).s());
    assertEquals(
        "ENDED", request.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_ENDED).s());
    assertEquals(
        "ENDED",
        PromotionStatus.from(
                request.expressionAttributeValues().get(PromotionDdbExpressions.VALUE_ENDED).s())
            .getCode());
  }

  private static PromotionScheduleDdbAdapterV1 repository(
      AtomicReference<UpdateItemRequest> captured, PromotionStatus responseStatus) {
    DynamoDbClient client =
        (DynamoDbClient)
            Proxy.newProxyInstance(
                PromotionScheduleDdbAdapterV1Test.class.getClassLoader(),
                new Class<?>[] {DynamoDbClient.class},
                (proxy, method, args) -> {
                  if ("updateItem".equals(method.getName())) {
                    captured.set((UpdateItemRequest) args[0]);
                    return UpdateItemResponse.builder()
                        .attributes(promotionItem(responseStatus))
                        .build();
                  }
                  if ("serviceName".equals(method.getName())) return "DynamoDb";
                  return null;
                });
    return new PromotionScheduleDdbAdapterV1(
        client, "PromotionTable", new PromotionScheduleValidator());
  }

  private static RecordPromotionPerformanceCommand command() {
    return RecordPromotionPerformanceCommand.of("promotion-1", 12L, 3L);
  }

  private static Map<String, AttributeValue> promotionItem(PromotionStatus status) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(PromotionDdbSchema.FIELD_ID, AttributeValue.fromS("promotion-1"));
    item.put(PromotionDdbSchema.FIELD_USER_SUB, AttributeValue.fromS("seller-1"));
    item.put(PromotionDdbSchema.FIELD_TARGET_TYPE, AttributeValue.fromS("PRODUCT"));
    item.put(PromotionDdbSchema.FIELD_TARGET_ID, AttributeValue.fromS("product-1"));
    item.put(PromotionDdbSchema.FIELD_TYPE, AttributeValue.fromS("MAIN_BANNER"));
    item.put(PromotionDdbSchema.FIELD_STATUS, AttributeValue.fromS(status.getCode()));
    item.put(PromotionDdbSchema.FIELD_PROMOTION_FEE, AttributeValue.fromN("1000"));
    item.put(PromotionDdbSchema.FIELD_START_AT, AttributeValue.fromN("1789756800000"));
    item.put(PromotionDdbSchema.FIELD_END_AT, AttributeValue.fromN("1789843200000"));
    item.put(PromotionDdbSchema.FIELD_CREATED_AT, AttributeValue.fromN("1789756800000"));
    item.put(PromotionDdbSchema.FIELD_UPDATED_AT, AttributeValue.fromN("1789756800000"));
    return item;
  }
}
