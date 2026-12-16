package com.memecommerce.promotion.infra.register.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.infra.ddb.mapper.PromotionItemMapper;
import java.time.*;
import java.util.*;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

/** 일반 재고에서 행사 풀로 이동하는 트랜잭션과 행사 스냅샷·분석 원본 저장. */
public final class TimeSalePreparationDdbAdapterV1 {
  private final DynamoDbClient ddb;
  private final String promotions,
      products,
      catalog,
      inventory,
      burstProducts,
      burstCatalog,
      burstInventory,
      analysis,
      retry;
  private final Clock clock;
  private final String orders;
  private final String routingTable;

  public TimeSalePreparationDdbAdapterV1(
      DynamoDbClient ddb,
      String promotions,
      String products,
      String catalog,
      String inventory,
      String burstProducts,
      String burstCatalog,
      String burstInventory,
      String analysis,
      String retry,
      Clock clock) {
    this(
        ddb,
        promotions,
        products,
        catalog,
        inventory,
        burstProducts,
        burstCatalog,
        burstInventory,
        analysis,
        retry,
        clock,
        null);
  }

  public TimeSalePreparationDdbAdapterV1(
      DynamoDbClient ddb,
      String promotions,
      String products,
      String catalog,
      String inventory,
      String burstProducts,
      String burstCatalog,
      String burstInventory,
      String analysis,
      String retry,
      Clock clock,
      String orders) {
    this(ddb, promotions, products, catalog, inventory, burstProducts, burstCatalog,
        burstInventory, analysis, retry, clock, orders, null);
  }

  public TimeSalePreparationDdbAdapterV1(DynamoDbClient ddb, String promotions, String products,
      String catalog, String inventory, String burstProducts, String burstCatalog,
      String burstInventory, String analysis, String retry, Clock clock, String orders, String routingTable) {
    this.routingTable = routingTable;
    this.orders = orders;
    this.ddb = ddb;
    this.promotions = promotions;
    this.products = products;
    this.catalog = catalog;
    this.inventory = inventory;
    this.burstProducts = burstProducts;
    this.burstCatalog = burstCatalog;
    this.burstInventory = burstInventory;
    this.analysis = analysis;
    this.retry = retry;
    this.clock = clock;
  }

  public List<Promotion> getDue(Instant now) {
    var result = new ArrayList<Promotion>();
    for (String status : List.of("COMING_SOON", "ACTIVE")) {
      Map<String, AttributeValue> cursor = null;
      do {
        var page =
            ddb.query(
                QueryRequest.builder()
                    .tableName(promotions)
                    .indexName("StatusStartAtIndex")
                    .keyConditionExpression("#st = :st AND startAt BETWEEN :from AND :until")
                    .filterExpression("#type = :type AND endAt > :now")
                    .expressionAttributeNames(Map.of("#st", "status", "#type", "type"))
                    .expressionAttributeValues(
                        Map.of(
                            ":st",
                            s(status),
                            ":type",
                            s("TIME_SALE"),
                            ":from",
                            n(now.minus(Duration.ofDays(1)).toEpochMilli()),
                            ":until",
                            n(now.plus(Duration.ofMinutes(20)).toEpochMilli()),
                            ":now",
                            n(now.toEpochMilli())))
                    .exclusiveStartKey(cursor)
                    .build());
        page.items().forEach(x -> result.add(PromotionItemMapper.toDomain(x)));
        cursor = page.lastEvaluatedKey();
      } while (cursor != null && !cursor.isEmpty());
    }
    return result;
  }

  public boolean isPrepared(String id) {
    return !get(analysis, "promotionId", id).isEmpty();
  }

  public boolean needsCapacity(Instant now) {
    boolean active = false;
    Map<String, AttributeValue> cursor = null;
    do {
      var page =
          ddb.query(
              QueryRequest.builder()
                  .tableName(analysis)
                  .indexName("PreparationStatusStartAtIndex")
                  .keyConditionExpression("preparationStatus = :st AND startAt <= :until")
                  .expressionAttributeValues(
                      Map.of(
                          ":st",
                          s("PREPARED"),
                          ":until",
                          n(now.plus(Duration.ofMinutes(20)).toEpochMilli())))
                  .exclusiveStartKey(cursor)
                  .build());
      for (var row : page.items()) {
        String id = text(row, "promotionId");
        if (row.containsKey("drainRequired") && Boolean.TRUE.equals(row.get("drainRequired").bool())) {
          // 행사 종료 후의 결제 승인과 복구 작업에도 준비 용량을 유지한다.
          if (routingTable == null || routingTable.isBlank()
              || !"CLOSED".equals(text(get(routingTable, "id", "CAMPAIGN#" + id), "phase"))) active = true;
          continue;
        }
        if ("CLOSED".equals(text(get(retry, "id", "CAMPAIGN#" + id), "campaignStatus"))) continue;
        if (Long.parseLong(row.get("endAt").n()) <= now.toEpochMilli()) continue;
        var copy = new HashMap<>(row);
        copy.put("id", s(id));
        var p = PromotionItemMapper.toDomain(copy);
        if (!"PRODUCT".equals(p.getTargetType().getCode())) {
          active = true;
          continue;
        }
        long available = 0;
        long reserved = 0;
        for (var allocation : p.getTimeSaleDetails().getStockAllocations()) {
          var pool = get(burstInventory, "id", allocation.inventoryId(p.getTargetId()));
          if (!id.equals(text(pool, "campaignId")))
            throw PromotionCustomException.operationFailed("행사 재고 풀 식별자가 일치하지 않습니다.", null);
          available = Math.addExact(available, Long.parseLong(pool.get("availableQty").n()));
          reserved = Math.addExact(reserved, Long.parseLong(pool.get("reservedQty").n()));
        }
        // 예약 소진은 결제 완료가 아니다. 취소/만료로 다시 판매할 수 있다.
        long paid = row.containsKey("paidQuantity") ? Long.parseLong(row.get("paidQuantity").n()) : 0;
        long allocated = row.containsKey("allocatedQuantity") ? Long.parseLong(row.get("allocatedQuantity").n()) : Long.MAX_VALUE;
        if (available > 0 || reserved > 0 || paid < allocated) active = true;
        else
          ddb.updateItem(
              UpdateItemRequest.builder()
                  .tableName(retry)
                  .key(key("id", "CAMPAIGN#" + id))
                  .updateExpression(
                      "SET campaignStatus = :closed, closedAt = if_not_exists(closedAt, :now),"
                          + " closeReason = :reason")
                  .expressionAttributeValues(
                      Map.of(
                          ":closed",
                          s("CLOSED"),
                          ":now",
                          n(now.toEpochMilli()),
                          ":reason",
                          s("SOLD_OUT")))
                  .build());
      }
      cursor = page.lastEvaluatedKey();
    } while (cursor != null && !cursor.isEmpty());
    return active;
  }

  public void prepare(Promotion p) {
    if (isPrepared(p.getId())) return;
    if (!"PRODUCT".equals(p.getTargetType().getCode())) {
      prepareDigital(p);
      return;
    }
    var source = get(products, "id", p.getTargetId());
    var sourceCatalog = get(catalog, "id", "PRODUCT#" + p.getTargetId());
    if (source.isEmpty() || sourceCatalog.isEmpty())
      throw PromotionCustomException.operationFailed("행사 상품·카탈로그 원본이 없습니다.", null);
    if (!p.getUserSub().equals(text(source, "userSub")))
      throw PromotionCustomException.operationFailed("행사 상품 소유자가 변경됐습니다.", null);
    var regularPrice = source.get("price");
    var salePrice = AttributeValue.fromN(p.getTimeSaleDetails().getUnitPrice());
    if (regularPrice == null || new java.math.BigDecimal(salePrice.n()).compareTo(new java.math.BigDecimal(regularPrice.n())) > 0)
      throw PromotionCustomException.operationFailed("타임세일 판매가가 현재 상품 판매가를 초과합니다.", null);
    var knownIds =
        source.containsKey("inventoryIds")
            ? source.get("inventoryIds").l().stream()
                .map(AttributeValue::s)
                .collect(java.util.stream.Collectors.toSet())
            : java.util.Set.of(p.getTargetId());
    if (p.getTimeSaleDetails().getStockAllocations().stream()
        .anyMatch(x -> !knownIds.contains(x.inventoryId(p.getTargetId()))))
      throw PromotionCustomException.operationFailed("승인된 상품에 존재하지 않는 타임세일 옵션입니다.", null);
    var tx = new ArrayList<TransactWriteItem>();
    // 승인 상태·기간·가격을 실제 원본과 함께 검증해 변경·취소와 경쟁하지 않게 한다.
    tx.add(
        check(
            promotions,
            "id",
            p.getId(),
            "(#st = :soon OR #st = :active) AND startAt = :start AND endAt = :end",
            Map.of("#st", "status"),
            Map.of(
                ":soon",
                s("COMING_SOON"),
                ":active",
                s("ACTIVE"),
                ":start",
                n(p.getStartAt().toEpochMilli()),
                ":end",
                n(p.getEndAt().toEpochMilli()))));
    tx.add(
        check(
            products,
            "id",
            p.getTargetId(),
            "(#st = :sale OR #st = :soon) AND price = :price AND saleStartAt <= :start AND saleEndAt >= :end",
            Map.of("#st", "status"),
            Map.of(
                ":sale",
                s("ON_SALE"),
                ":soon",
                s("COMING_SOON"),
                ":price",
                regularPrice,
                ":start",
                n(p.getStartAt().toEpochMilli()),
                ":end",
                n(p.getEndAt().toEpochMilli()))));
    var previousCampaigns = new HashSet<String>();
    for (var allocation : p.getTimeSaleDetails().getStockAllocations()) {
      String id = allocation.inventoryId(p.getTargetId());
      long qty = allocation.getQuantity();
      String previous = text(get(burstInventory, "id", id), "campaignId");
      if (!previous.isBlank() && !previous.equals(p.getId()) && previousCampaigns.add(previous))
        tx.add(
            check(
                analysis,
                "promotionId",
                previous,
                "preparationStatus = :settled",
                Map.of(),
                Map.of(":settled", s("SETTLED"))));

      tx.add(
          TransactWriteItem.builder()
              .update(
                  Update.builder()
                      .tableName(inventory)
                      .key(key("id", id))
                      .conditionExpression("availableQty >= :qty AND totalQty >= :qty")
                      .updateExpression(
                          "SET availableQty = availableQty - :qty, totalQty = totalQty - :qty,"
                              + " updatedAt = :now ADD ver :one")
                      .expressionAttributeValues(
                          Map.of(":qty", n(qty), ":now", n(clock.millis()), ":one", n(1)))
                      .build())
              .build());
      var item = new HashMap<String, AttributeValue>();
      item.put("id", s(id));
      item.put("campaignId", s(p.getId()));
      item.put("availableQty", n(qty));
      item.put("reservedQty", n(0));
      item.put("totalQty", n(qty));
      item.put("ver", n(1));
      item.put("createdAt", n(clock.millis()));
      item.put("updatedAt", n(clock.millis()));
      tx.add(
          TransactWriteItem.builder()
              .put(
                  Put.builder()
                      .tableName(burstInventory)
                      .item(item)
                      .conditionExpression(
                          "attribute_not_exists(id) OR (availableQty = :zero AND reservedQty ="
                              + " :zero AND totalQty = :zero)")
                      .expressionAttributeValues(Map.of(":zero", n(0)))
                      .build())
              .build());
    }
    var snapshot = new HashMap<>(source);
    snapshot.put("status", s("ON_SALE"));
    snapshot.put("price", salePrice);
    snapshot.put("campaignId", s(p.getId()));
    snapshot.put("saleStartAt", n(p.getStartAt().toEpochMilli()));
    snapshot.put("saleEndAt", n(p.getEndAt().toEpochMilli()));
    snapshot.put(
        "inventoryIds",
        AttributeValue.fromL(
            p.getTimeSaleDetails().getStockAllocations().stream()
                .map(x -> s(x.inventoryId(p.getTargetId())))
                .toList()));
    var view = new HashMap<>(sourceCatalog);
    view.put("price", salePrice);
    view.put("campaignId", s(p.getId()));
    view.put("saleStartAt", n(p.getStartAt().toEpochMilli()));
    view.put("saleEndAt", n(p.getEndAt().toEpochMilli()));
    tx.add(
        put(
            burstProducts,
            snapshot,
            "attribute_not_exists(id) OR saleEndAt < :start",
            Map.of(":start", n(p.getStartAt().toEpochMilli()))));
    tx.add(
        put(
            burstCatalog,
            view,
            "attribute_not_exists(id) OR saleEndAt < :start",
            Map.of(":start", n(p.getStartAt().toEpochMilli()))));
    var record = new HashMap<>(PromotionItemMapper.toItem(p));
    record.remove("id");
    record.put("promotionId", s(p.getId()));
    record.put("preparationStatus", s("PREPARED"));
    record.put("preparedAt", n(clock.millis()));
    if (routingTable != null && !routingTable.isBlank()) record.put("drainRequired", AttributeValue.fromBool(true));
    record.put(
        "allocatedQuantity",
        n(
            p.getTimeSaleDetails().getStockAllocations().stream()
                .mapToLong(x -> x.getQuantity())
                .sum()));
    tx.add(put(analysis, record, "attribute_not_exists(promotionId)", Map.of()));
    ddb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(tx).build());
  }

  private void prepareDigital(Promotion p) {
    String id = p.getTargetType().getCode() + "#" + p.getTargetId();
    var source = get(catalog, "id", id);
    if (source.isEmpty() || !p.getUserSub().equals(text(source, "ownerSub")))
      throw PromotionCustomException.operationFailed("행사 아이템 카탈로그 소유자를 확인할 수 없습니다.", null);
    var view = new HashMap<>(source);
    view.put("campaignId", s(p.getId()));
    view.put("saleStartAt", n(p.getStartAt().toEpochMilli()));
    view.put("saleEndAt", n(p.getEndAt().toEpochMilli()));
    var record = new HashMap<>(PromotionItemMapper.toItem(p));
    record.remove("id");
    record.put("promotionId", s(p.getId()));
    record.put("preparationStatus", s("PREPARED"));
    record.put("preparedAt", n(clock.millis()));
    if (routingTable != null && !routingTable.isBlank()) record.put("drainRequired", AttributeValue.fromBool(true));
    var tx = List.of(
        check(promotions, "id", p.getId(), "(#st = :soon OR #st = :active) AND startAt = :start AND endAt = :end",
            Map.of("#st", "status"), Map.of(":soon", s("COMING_SOON"), ":active", s("ACTIVE"),
                ":start", n(p.getStartAt().toEpochMilli()), ":end", n(p.getEndAt().toEpochMilli()))),
        check(catalog, "id", id, "ownerSub = :owner AND (#st = :sale OR #st = :soon) AND price = :price AND saleStartAt <= :start AND saleEndAt >= :end",
            Map.of("#st", "status"), Map.of(":owner", s(p.getUserSub()), ":sale", s("ON_SALE"), ":soon", s("COMING_SOON"),
                ":price", AttributeValue.fromN(p.getTimeSaleDetails().getUnitPrice()),
                ":start", n(p.getStartAt().toEpochMilli()), ":end", n(p.getEndAt().toEpochMilli()))),
        put(burstCatalog, view, "attribute_not_exists(id) OR saleEndAt < :start", Map.of(":start", n(p.getStartAt().toEpochMilli()))),
        put(analysis, record, "attribute_not_exists(promotionId)", Map.of()));
    ddb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(tx).build());
  }

  public void settleDue(Instant now) {
    for (String preparationStatus : List.of("PREPARED", "SETTLED")) {
      Map<String, AttributeValue> cursor = null;
      do {
        var page =
            ddb.query(
                QueryRequest.builder()
                    .tableName(analysis)
                    .indexName("PreparationStatusStartAtIndex")
                    .keyConditionExpression(
                        "preparationStatus = :st AND startAt BETWEEN :from AND :now")
                    .expressionAttributeValues(
                        Map.of(
                            ":st",
                            s(preparationStatus),
                            ":from",
                            n(now.minus(Duration.ofDays(90)).toEpochMilli()),
                            ":now",
                            n(now.plus(Duration.ofMinutes(20)).toEpochMilli())))
                    .exclusiveStartKey(cursor)
                    .build());
        for (var row : page.items()) {
          String promotionId = text(row, "promotionId");
          refreshAnalysis(promotionId, now);
          var actual = get(promotions, "id", promotionId);
          boolean closed =
              "CLOSED".equals(text(get(retry, "id", "CAMPAIGN#" + promotionId), "campaignStatus"));
          if (Long.parseLong(row.get("endAt").n()) > now.toEpochMilli()
              && !closed
              && !Set.of("CANCELLED", "DELETED", "ENDED").contains(text(actual, "status")))
            continue;
          // 종료 후에도 이미 접수한 주문의 재고 예약·결제가 끝날 때까지 행사 풀을 보존한다.
          if (row.containsKey("drainRequired") && Boolean.TRUE.equals(row.get("drainRequired").bool())
              && (routingTable == null || routingTable.isBlank()
                  || !"CLOSED".equals(text(get(routingTable, "id", "CAMPAIGN#" + promotionId), "phase"))))
            continue;
          ddb.updateItem(
              UpdateItemRequest.builder()
                  .tableName(retry)
                  .key(key("id", "CAMPAIGN#" + promotionId))
                  .updateExpression(
                      "SET campaignStatus = :closed, closedAt = if_not_exists(closedAt, :now)")
                  .expressionAttributeValues(
                      Map.of(":closed", s("CLOSED"), ":now", n(now.toEpochMilli())))
                  .build());
          var copy = new HashMap<>(row);
          copy.put("id", s(promotionId));
          Promotion p = PromotionItemMapper.toDomain(copy);
          boolean pending = false;
          for (var allocation : p.getTimeSaleDetails().getStockAllocations()) {
            String id = allocation.inventoryId(p.getTargetId());
            var pool = get(burstInventory, "id", id);
            if ("SETTLED".equals(preparationStatus)
                && !promotionId.equals(text(pool, "campaignId"))) continue;
            if (!promotionId.equals(text(pool, "campaignId")))
              throw PromotionCustomException.operationFailed("행사 재고 풀 식별자가 일치하지 않습니다.", null);
            long qty = Long.parseLong(pool.get("availableQty").n());
            pending |= Long.parseLong(pool.get("reservedQty").n()) > 0;
            if (qty == 0) continue;
            ddb.transactWriteItems(
                TransactWriteItemsRequest.builder()
                    .transactItems(
                        TransactWriteItem.builder()
                            .update(
                                Update.builder()
                                    .tableName(burstInventory)
                                    .key(key("id", id))
                                    .conditionExpression(
                                        "campaignId = :campaign AND availableQty = :qty AND"
                                            + " totalQty >= :qty")
                                    .updateExpression(
                                        "SET availableQty = availableQty - :qty, totalQty ="
                                            + " totalQty - :qty, updatedAt = :now ADD ver :one")
                                    .expressionAttributeValues(
                                        Map.of(
                                            ":campaign",
                                            s(promotionId),
                                            ":qty",
                                            n(qty),
                                            ":now",
                                            n(now.toEpochMilli()),
                                            ":one",
                                            n(1)))
                                    .build())
                            .build(),
                        TransactWriteItem.builder()
                            .update(
                                Update.builder()
                                    .tableName(inventory)
                                    .key(key("id", id))
                                    .conditionExpression("attribute_exists(id)")
                                    .updateExpression(
                                        "SET availableQty = availableQty + :qty, totalQty ="
                                            + " totalQty + :qty, updatedAt = :now ADD ver :one")
                                    .expressionAttributeValues(
                                        Map.of(
                                            ":qty",
                                            n(qty),
                                            ":now",
                                            n(now.toEpochMilli()),
                                            ":one",
                                            n(1)))
                                    .build())
                            .build(),
                        TransactWriteItem.builder()
                            .update(
                                Update.builder()
                                    .tableName(analysis)
                                    .key(key("promotionId", promotionId))
                                    .conditionExpression("attribute_exists(promotionId)")
                                    .updateExpression("ADD returnedQuantity :qty")
                                    .expressionAttributeValues(Map.of(":qty", n(qty)))
                                    .build())
                            .build())
                    .build());
          }
          if (!pending)
            ddb.updateItem(
                UpdateItemRequest.builder()
                    .tableName(analysis)
                    .key(key("promotionId", promotionId))
                    .updateExpression(
                        "SET preparationStatus = :settled, settledAt = if_not_exists(settledAt,"
                            + " :now)")
                    .expressionAttributeValues(
                        Map.of(":settled", s("SETTLED"), ":now", n(now.toEpochMilli())))
                    .build());
        }
        cursor = page.lastEvaluatedKey();
      } while (cursor != null && !cursor.isEmpty());
    }
  }

  private void refreshAnalysis(String promotionId, Instant now) {
    if (orders == null) return;
    long paidCount = 0, paidQty = 0, refundedCount = 0;
    java.math.BigDecimal sales = java.math.BigDecimal.ZERO;
    Map<String, AttributeValue> cursor = null;
    do {
      var page =
          ddb.query(
              QueryRequest.builder()
                  .tableName(orders)
                  .indexName("CampaignIdPaidAtIndex")
                  .keyConditionExpression("campaignId = :id AND paidAt <= :now")
                  .expressionAttributeValues(
                      Map.of(":id", s(promotionId), ":now", n(now.toEpochMilli())))
                  .exclusiveStartKey(cursor)
                  .build());
      for (var item : page.items()) {
        paidCount++;
        if ("REFUNDED".equals(text(item, "status"))) refundedCount++;
        if (item.containsKey("quantity"))
          paidQty = Math.addExact(paidQty, Long.parseLong(item.get("quantity").n()));
        if (item.containsKey("totalPrice"))
          sales = sales.add(new java.math.BigDecimal(item.get("totalPrice").n()));
      }
      cursor = page.lastEvaluatedKey();
    } while (cursor != null && !cursor.isEmpty());
    ddb.updateItem(
        UpdateItemRequest.builder()
            .tableName(analysis)
            .key(key("promotionId", promotionId))
            .conditionExpression("attribute_exists(promotionId)")
            .updateExpression(
                "SET paidOrderCount = :count, paidQuantity = :qty, grossSalesAmount = :amount,"
                    + " refundedOrderCount = :refunds, metricsAsOfAt = :now")
            .expressionAttributeValues(
                Map.of(
                    ":count",
                    n(paidCount),
                    ":qty",
                    n(paidQty),
                    ":amount",
                    AttributeValue.fromN(sales.toPlainString()),
                    ":refunds",
                    n(refundedCount),
                    ":now",
                    n(now.toEpochMilli())))
            .build());
  }

  private Map<String, AttributeValue> get(String table, String field, String id) {
    return ddb.getItem(
            GetItemRequest.builder()
                .tableName(table)
                .key(key(field, id))
                .consistentRead(true)
                .build())
        .item();
  }

  private static TransactWriteItem put(
      String table,
      Map<String, AttributeValue> item,
      String condition,
      Map<String, AttributeValue> values) {
    var b = Put.builder().tableName(table).item(item).conditionExpression(condition);
    if (!values.isEmpty()) b.expressionAttributeValues(values);
    return TransactWriteItem.builder().put(b.build()).build();
  }

  private static TransactWriteItem check(
      String table,
      String field,
      String id,
      String condition,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    return TransactWriteItem.builder()
        .conditionCheck(
            ConditionCheck.builder()
                .tableName(table)
                .key(key(field, id))
                .conditionExpression(condition)
                .expressionAttributeNames(names.isEmpty() ? null : names)
                .expressionAttributeValues(values)
                .build())
        .build();
  }

  private static Map<String, AttributeValue> key(String field, String id) {
    return Map.of(field, s(id));
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static String text(Map<String, AttributeValue> item, String field) {
    return item.getOrDefault(field, s("")).s();
  }
}
