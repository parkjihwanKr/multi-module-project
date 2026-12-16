package com.memecommerce.product.infra.export.repository;

import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

/** 최신 옵션 재고를 합산하고 상품 상태와 Catalog 이벤트를 함께 저장한다. */
final class ProductStockStatusDdbAdapter {
  private final DynamoDbClient ddb;
  private final String products;
  private final String inventories;
  private final String outbox;

  ProductStockStatusDdbAdapter(
      DynamoDbClient ddb, String products, String inventories, String outbox) {
    this.ddb = ddb;
    this.products = products;
    this.inventories = inventories;
    this.outbox = outbox;
  }

  void synchronize(String productId, Instant now) {
    for (int attempt = 0; attempt < 5; attempt++) {
      Map<String, AttributeValue> item = get(products, "id", productId);
      // 상품 초안 생성 전 재고 INSERT는 판매 상태를 변경하지 않는다.
      if (item.isEmpty()) return;
      Product product = ProductItemMapper.toDomain(item);
      ProductStatus previous = product.getStatus();
      if (previous != ProductStatus.ON_SALE
          && previous != ProductStatus.TEMPORARILY_SOLD_OUT
          && previous != ProductStatus.SOLD_OUT) return;

      List<String> ids =
          product.getInventoryIds().isEmpty() ? List.of(productId) : product.getInventoryIds();
      long available = 0;
      long reserved = 0;
      List<TransactWriteItem> checks = new ArrayList<>();
      for (String id : ids) {
        Map<String, AttributeValue> stock = get(inventories, "id", id);
        if (stock.isEmpty())
          throw ProductCustomException.operationFailed("상품 옵션 재고를 찾을 수 없습니다: " + id);
        available = Math.addExact(available, number(stock, "availableQty"));
        reserved = Math.addExact(reserved, number(stock, "reservedQty"));
        checks.add(
            TransactWriteItem.builder()
                .conditionCheck(
                    ConditionCheck.builder()
                        .tableName(inventories)
                        .key(Map.of("id", s(id)))
                        .conditionExpression(
                            "availableQty = :available AND reservedQty = :reserved")
                        .expressionAttributeValues(
                            Map.of(
                                ":available",
                                stock.get("availableQty"),
                                ":reserved",
                                stock.get("reservedQty")))
                        .build())
                .build());
      }
      ProductStatus next =
          available > 0
              ? ProductStatus.ON_SALE
              : reserved > 0 ? ProductStatus.TEMPORARILY_SOLD_OUT : ProductStatus.SOLD_OUT;
      if (product.getSaleEndAt() != null && !product.getSaleEndAt().isAfter(now))
        next = ProductStatus.SALE_ENDED;
      // 1) 판매 상태가 같으면 상품 버전·수정 시각과 Catalog 이벤트를 변경하지 않는다.
      if (next == previous) return;
      long version = product.getVer();
      List<TransactWriteItem> writes = new ArrayList<>();
      // 2) 실제 상태 전이만 상품 버전과 읽은 재고 조건을 검증하여 저장한다.
      writes.add(
          TransactWriteItem.builder()
              .update(
                  Update.builder()
                      .tableName(products)
                      .key(Map.of("id", s(productId)))
                      .conditionExpression("#st = :previous AND ver = :ver")
                      .updateExpression(
                          "SET #st = :next, statusCreatedAt = :statusTime, updatedAt = :now ADD ver"
                              + " :one")
                      .expressionAttributeNames(Map.of("#st", "status"))
                      .expressionAttributeValues(
                          Map.of(
                              ":previous",
                              s(previous.getCode()),
                              ":next",
                              s(next.getCode()),
                              ":statusTime",
                              s(next.getCode() + "#" + now.toEpochMilli()),
                              ":now",
                              n(now.toEpochMilli()),
                              ":ver",
                              n(version),
                              ":one",
                              n(1)))
                      .build())
              .build());
      writes.add(catalogEvent(product, next, version + 1, now));
      if (next != previous) {
        String oldCount = countField(previous);
        String newCount = countField(next);
        if (!java.util.Objects.equals(oldCount, newCount)) {
          Map<String, String> names = new HashMap<>();
          String expression = "SET updatedAt = :now ADD ";
          if (oldCount != null) {
            names.put("#old", oldCount);
            expression += "#old :minus";
          }
          if (newCount != null) {
            names.put("#new", newCount);
            expression += (oldCount == null ? "" : ", ") + "#new :one";
          }
          Map<String, AttributeValue> values = new HashMap<>();
          values.put(":now", n(now.toEpochMilli()));
          if (oldCount != null) values.put(":minus", n(-1));
          if (newCount != null) values.put(":one", n(1));
          writes.add(
              TransactWriteItem.builder()
                  .update(
                      Update.builder()
                          .tableName(products)
                          .key(Map.of("id", s(ProductSummary.idOf(product.getUserSub()))))
                          .updateExpression(expression)
                          .expressionAttributeNames(names)
                          .expressionAttributeValues(values)
                          .build())
                  .build());
        }
      }
      // DynamoDB 제한 이내에서는 읽은 옵션 버전도 원자적으로 검증한다.
      // 더 큰 목록은 모든 옵션을 읽고 Product 버전으로 소비자 간 순서를 보장하며 후속 Stream으로 수렴한다.
      if (writes.size() + checks.size() <= 100) writes.addAll(checks);
      try {
        ddb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(writes).build());
        return;
      } catch (TransactionCanceledException exception) {
        if (exception.cancellationReasons().stream()
            .noneMatch(reason -> "ConditionalCheckFailed".equals(reason.code()))) throw exception;
      }
    }
    throw ProductCustomException.operationFailed("재고 변경이 진행 중이므로 상품 상태 동기화를 재시도해야 합니다.");
  }

  private TransactWriteItem catalogEvent(
      Product product, ProductStatus status, long version, Instant now) {
    String id = "STOCK_STATUS#" + product.getId() + "#" + version;
    String payload;
    try {
      payload =
          JsonMapperFactory.defaultMapper()
              .writeValueAsString(
                  Map.of(
                      "id",
                      product.getId(),
                      "status",
                      status.getCode(),
                      "productVersion",
                      version));
    } catch (Exception exception) {
      throw ProductCustomException.operationFailed("상품 재고 상태 이벤트 직렬화에 실패했습니다.", exception);
    }
    return TransactWriteItem.builder()
        .put(
            Put.builder()
                .tableName(outbox)
                .item(
                    Map.of(
                        "id",
                        s(id),
                        "sourceType",
                        s("PRODUCT"),
                        "sourceId",
                        s(product.getId()),
                        "eventType",
                        s("STOCK_STATUS_CHANGED"),
                        "payload",
                        s(payload),
                        "status",
                        s("PENDING"),
                        "retryCount",
                        n(0),
                        "createdAt",
                        s(now.toString()),
                        "updatedAt",
                        s(now.toString()),
                        "availableAt",
                        s(now.toString())))
                .conditionExpression("attribute_not_exists(id)")
                .build())
        .build();
  }

  private static String countField(ProductStatus status) {
    return switch (status) {
      case ON_SALE, TEMPORARILY_SOLD_OUT -> "onSaleCount";
      case SOLD_OUT -> "soldOutCount";
      default -> null;
    };
  }

  private Map<String, AttributeValue> get(String table, String key, String id) {
    return ddb.getItem(
            GetItemRequest.builder()
                .tableName(table)
                .key(Map.of(key, s(id)))
                .consistentRead(true)
                .build())
        .item();
  }

  private static long number(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    if (value == null || value.n() == null)
      throw ProductCustomException.operationFailed("재고 수량이 없습니다: " + field);
    return Long.parseLong(value.n());
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
