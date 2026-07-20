package com.memecommerce.product.infra.consumer.event.repository;

import com.memecommerce.product.port.consumer.event.usecase.command.ApplyProductSaleScheduleCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class ProductSaleScheduleDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String productsTable;

  public ProductSaleScheduleDdbAdapterV1(DynamoDbClient dynamoDbClient, String productsTable) {
    this.dynamoDbClient = Objects.requireNonNull(dynamoDbClient);
    this.productsTable = requireText("productsTable", productsTable);
  }

  public boolean apply(ApplyProductSaleScheduleCommand command, Instant now) {
    Map<String, AttributeValue> product = dynamoDbClient.getItem(GetItemRequest.builder()
        .tableName(productsTable)
        .key(Map.of("id", AttributeValue.fromS(command.getProductId())))
        .consistentRead(true)
        .build()).item();
    String userSub = stringValue(product, "userSub");
    if (userSub == null || userSub.isBlank()) throw new IllegalStateException("Scheduled product does not have an owner");

    long storedStart = numberValue(product, "saleStartAt");
    long storedEnd = numberValue(product, "saleEndAt");
    long messageStart = command.getSaleStartAt().toEpochMilli();
    long messageEnd = command.getSaleEndAt().toEpochMilli();
    String currentStatus = stringValue(product, "status");
    if (!isApplicable(
        command.getAction(), currentStatus, storedStart, storedEnd, messageStart, messageEnd, now)) return false;

    boolean startAction = "START".equals(command.getAction());
    String targetStatus = startAction ? "ON_SALE" : "SALE_ENDED";
    long nowMillis = now.toEpochMilli();
    try {
      dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(
          TransactWriteItem.builder().update(productStatusUpdate(
              command.getProductId(), startAction, targetStatus, messageStart, messageEnd, nowMillis)).build(),
          TransactWriteItem.builder().update(
              productSummaryUpdate(userSub, startAction, currentStatus, nowMillis)).build()).build());
      return true;
    } catch (TransactionCanceledException ignored) {
      return false;
    }
  }

  private Update productStatusUpdate(String productId, boolean startAction, String targetStatus,
      long start, long end, long now) {
    String statusCondition = startAction
        ? "#status = :comingSoon"
        : "#status IN (:comingSoon, :onSale)";
    return Update.builder()
        .tableName(productsTable)
        .key(Map.of("id", AttributeValue.fromS(productId)))
        .conditionExpression(statusCondition + " AND #start = :start AND #end = :end")
        .updateExpression("SET #status = :target, #updatedAt = :now, #statusCreatedAt = :statusCreatedAt ADD #ver :one")
        .expressionAttributeNames(Map.of(
            "#status", "status", "#start", "saleStartAt", "#end", "saleEndAt",
            "#updatedAt", "updatedAt", "#statusCreatedAt", "statusCreatedAt", "#ver", "ver"))
        .expressionAttributeValues(Map.of(
            ":comingSoon", AttributeValue.fromS("COMING_SOON"),
            ":onSale", AttributeValue.fromS("ON_SALE"),
            ":target", AttributeValue.fromS(targetStatus), ":start", AttributeValue.fromN(Long.toString(start)),
            ":end", AttributeValue.fromN(Long.toString(end)), ":now", AttributeValue.fromN(Long.toString(now)),
            ":statusCreatedAt", AttributeValue.fromS(targetStatus + "#" + now), ":one", AttributeValue.fromN("1")))
        .build();
  }

  private Update productSummaryUpdate(
      String userSub, boolean startAction, String currentStatus, long now) {
    String expression;
    Map<String, String> names;
    if (startAction) {
      expression = "SET #updatedAt = :now ADD #comingSoonCount :minusOne, #onSaleCount :one";
      names = Map.of(
          "#updatedAt", "updatedAt",
          "#comingSoonCount", "comingSoonCount",
          "#onSaleCount", "onSaleCount");
    } else if ("COMING_SOON".equals(currentStatus)) {
      expression = "SET #updatedAt = :now ADD #comingSoonCount :minusOne";
      names = Map.of("#updatedAt", "updatedAt", "#comingSoonCount", "comingSoonCount");
    } else {
      expression = "SET #updatedAt = :now ADD #onSaleCount :minusOne";
      names = Map.of("#updatedAt", "updatedAt", "#onSaleCount", "onSaleCount");
    }
    return Update.builder()
        .tableName(productsTable)
        .key(Map.of("id", AttributeValue.fromS("PRODUCT_SUMMARY#" + userSub)))
        .updateExpression(expression)
        .expressionAttributeNames(names)
        .expressionAttributeValues(Map.of(
            ":now", AttributeValue.fromN(Long.toString(now)),
            ":minusOne", AttributeValue.fromN("-1"),
            ":one", AttributeValue.fromN("1")))
        .build();
  }

  private static boolean isApplicable(String action, String currentStatus,
      long storedStart, long storedEnd, long messageStart, long messageEnd, Instant now) {
    if (storedStart != messageStart || storedEnd != messageEnd) return false;
    return switch (action) {
      case "START" -> "COMING_SOON".equals(currentStatus)
          && !now.isBefore(Instant.ofEpochMilli(messageStart))
          && now.isBefore(Instant.ofEpochMilli(messageEnd));
      case "END" -> ("COMING_SOON".equals(currentStatus) || "ON_SALE".equals(currentStatus))
          && !now.isBefore(Instant.ofEpochMilli(messageEnd));
      default -> false;
    };
  }

  private static String stringValue(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    return value == null ? null : value.s();
  }

  private static long numberValue(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    if (value == null || value.n() == null) throw new IllegalStateException("Scheduled product is missing " + field);
    return Long.parseLong(value.n());
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " must not be blank");
    return value;
  }
}
