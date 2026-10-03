package com.memecommerce.order.infra.ddb.repository;

import com.memecommerce.order.domain.entity.*;
import com.memecommerce.order.domain.exception.*;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.time.Instant;
import java.util.*;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

/** 주문과 재고 예약의 원자적 변경 경계. 모든 테이블은 같은 계정·리전에 있어야 한다. */
public final class OrderLineTxnRepository {
  private final DynamoDbClient ddb;
  private final String orders;
  private final String outbox;
  private final String inventory;
  private final String reservations;

  public OrderLineTxnRepository(
      DynamoDbClient ddb, String orders, String outbox, String inventory, String reservations) {
    this.ddb = Objects.requireNonNull(ddb);
    this.orders = Objects.requireNonNull(orders);
    this.outbox = Objects.requireNonNull(outbox);
    this.inventory = inventory;
    this.reservations = reservations;
  }

  public Optional<Order> get(String id) {
    Map<String, AttributeValue> item = read(id);
    return item.isEmpty() ? Optional.empty() : Optional.of(OrderItemMapper.toDomain(item));
  }

  private Map<String, AttributeValue> read(String id) {
    return ddb.getItem(
            GetItemRequest.builder()
                .tableName(orders)
                .key(Map.of("id", s(id)))
                .consistentRead(true)
                .build())
        .item();
  }

  public Order prepare(Order order) {
    if (order.getLines().isEmpty() || order.getLines().size() > 20)
      throw OrderCustomException.invalidArgument("주문 항목은 1개 이상 20개 이하여야 합니다.");
    List<TransactWriteItem> tx = new ArrayList<>();
    tx.add(put(orders, OrderItemMapper.toItem(order), "attribute_not_exists(id)"));
    Instant now = order.getCreatedAt();
    for (OrderLine line : order.getLines()) {
      if (line.getTargetType() != OrderType.PRODUCT) continue;
      tx.add(stock(line, "RESERVE", now));
      Map<String, AttributeValue> hold = new HashMap<>();
      hold.put("orderId", s(line.getReservationId()));
      hold.put("parentOrderId", s(order.getId()));
      hold.put("productId", s(line.getInventoryId()));
      hold.put("baseProductId", s(line.getTargetId()));
      if (line.getTargetItemColor() != null) {
        hold.put("targetItemColor", s(line.getTargetItemColor()));
        hold.put("targetItemSize", s(line.getTargetItemSize()));
      }
      hold.put("quantity", n(line.getQuantity()));
      hold.put("status", s("HELD"));
      hold.put("createdAt", n(now.toEpochMilli()));
      hold.put("updatedAt", n(now.toEpochMilli()));
      // 주문 만료 이벤트가 예약을 함께 해제한다. 개별 예약 만료 GSI에는 올리지 않는다.
      hold.put("orderExpiresAt", n(order.getExpiresAt().toEpochMilli()));
      // HELD 상태에서는 TTL로 삭제하지 않는다. 해제/소비 완료 후에만 정리한다.
      hold.put("ver", n(1));
      hold.put("orderedSub", s(order.getOrderedSub()));
      hold.put("idempotencyKey", s(order.getIdempotencyKey()));
      tx.add(put(requireTable(reservations), hold, "attribute_not_exists(orderId)"));
    }
    Map<String, AttributeValue> event = new HashMap<>();
    event.put("id", s("ORDER_EXPIRE#" + order.getId()));
    event.put("orderId", s(order.getId()));
    event.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_ORDER_EXPIRE));
    event.put("status", s("PENDING"));
    event.put("createdAt", n(now.toEpochMilli()));
    event.put("updatedAt", n(now.toEpochMilli()));
    event.put("expiresAt", n(order.getExpiresAt().toEpochMilli()));
    tx.add(put(outbox, event, "attribute_not_exists(id)"));
    tx.add(summary(order, null, "paymentPendingCount", now));
    Map<String, AttributeValue> history = new HashMap<>(OrderItemMapper.toItem(order));
    history.put("id", s(OrderHistorySummary.ID_PREFIX + order.getId()));
    tx.add(put(orders, history, "attribute_not_exists(id)"));
    try {
      ddb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(tx).build());
      return order;
    } catch (TransactionCanceledException e) {
      Optional<Order> existing = get(order.getId());
      if (existing.isPresent() && sameOrder(existing.get(), order)) return existing.get();
      if (inventoryConditionFailed(tx, e))
        throw new OrderCustomException(OrderExceptionCode.OUT_OF_STOCK);
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private boolean inventoryConditionFailed(
      List<TransactWriteItem> tx, TransactionCanceledException exception) {
    List<CancellationReason> reasons = exception.cancellationReasons();
    if (reasons == null || reasons.size() != tx.size()) return false;
    for (int index = 0; index < tx.size(); index++) {
      Update update = tx.get(index).update();
      if (update != null
          && Objects.equals(inventory, update.tableName())
          && "ConditionalCheckFailed".equals(reasons.get(index).code())) return true;
    }
    return false;
  }

  public static boolean sameOrder(Order a, Order b) {
    return Objects.equals(a.getOrderedSub(), b.getOrderedSub())
        && Objects.equals(a.getIdempotencyKey(), b.getIdempotencyKey())
        && Objects.equals(a.getRecipientName(), b.getRecipientName())
        && Objects.equals(a.getRecipientPhoneNumber(), b.getRecipientPhoneNumber())
        && Objects.equals(a.getRecipientAddress(), b.getRecipientAddress())
        && Objects.equals(a.getShippingMemo(), b.getShippingMemo())
        && a.getLines().size() == b.getLines().size()
        && a.getLines().stream()
            .allMatch(
                x ->
                    b.getLines().stream()
                        .anyMatch(
                            y ->
                                x.getTargetType() == y.getTargetType()
                                    && x.getTargetId().equals(y.getTargetId())
                                    && Objects.equals(
                                        x.getTargetItemColor(), y.getTargetItemColor())
                                    && Objects.equals(x.getTargetItemSize(), y.getTargetItemSize())
                                    && x.getQuantity() == y.getQuantity()
                                    && x.getUnitPrice().compareTo(y.getUnitPrice()) == 0));
  }

  /** 만료와 결제 승인은 같은 주문 상태를 조건부로 선점한다. */
  public void claimPayment(
      String id,
      String sub,
      String key,
      String paymentKey,
      String provider,
      String currency,
      Instant now) {
    Map<String, String> names = Map.of("#status", "status", "#expiresAt", "expiresAt");
    Map<String, AttributeValue> values =
        new HashMap<>(
            Map.of(
                ":pending",
                s("PAYMENT_PENDING"),
                ":confirming",
                s("PAYMENT_CONFIRMING"),
                ":now",
                n(now.toEpochMilli()),
                ":sub",
                s(sub),
                ":key",
                s(key),
                ":paymentKey",
                s(paymentKey),
                ":provider",
                s(provider),
                ":currency",
                s(currency),
                ":one",
                n(1)));
    try {
      ddb.updateItem(
          UpdateItemRequest.builder()
              .tableName(orders)
              .key(Map.of("id", s(id)))
              .conditionExpression(
                  "orderedSub = :sub AND ("
                      + OrderDdbExpressions.CONDITION_LINE_PENDING_ACTIVE
                      + ")")
              .updateExpression(
                  "SET #status = :confirming, confirmKey = :key, confirmPaymentKey = :paymentKey,"
                      + " confirmProvider = :provider, confirmCurrency = :currency, updatedAt ="
                      + " :now ADD ver :one")
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .build());
    } catch (ConditionalCheckFailedException e) {
      Map<String, AttributeValue> current = read(id);
      if (s(sub).equals(current.get("orderedSub"))
          && s(key).equals(current.get("confirmKey"))
          && s(paymentKey).equals(current.get("confirmPaymentKey"))
          && s(provider).equals(current.get("confirmProvider"))
          && s(currency).equals(current.get("confirmCurrency"))
          && Set.of("PAYMENT_CONFIRMING", "PAID")
              .contains(current.getOrDefault("status", s("")).s())) return;
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void failed(String id, String key, Instant now) {
    finish(id, false, key, now);
  }

  public void expire(String id, Instant now) {
    finish(id, false, null, now);
  }

  public void paid(String id, String key, Instant now) {
    finish(id, true, key, now);
  }

  public Order cancel(String id, Instant now) {
    finish(id, false, null, now, true);
    return get(id).orElseThrow();
  }

  private void finish(String id, boolean paid, String key, Instant now) {
    finish(id, paid, key, now, false);
  }

  private void finish(String id, boolean paid, String key, Instant now, boolean manualCancel) {
    Order order = get(id).orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    if (order.getLines().isEmpty()) throw OrderCustomException.invalidArgument("항목 기반 주문이 아닙니다.");
    if (paid && order.getStatus() == OrderStatus.PAID) {
      if (!s(key).equals(read(id).get("confirmKey")))
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      return;
    }
    if (!paid && key == null && order.getStatus() == OrderStatus.PAYMENT_CONFIRMING)
      throw OrderCustomException.operationFailed("결제 승인 상태 확인이 필요합니다: " + id);
    if (!paid && key == null && order.getStatus() != OrderStatus.PAYMENT_PENDING) return;
    if (!paid && key != null && order.getStatus() == OrderStatus.CANCELLED) return;
    if (!paid && key == null && !manualCancel && now.isBefore(order.getExpiresAt()))
      throw OrderCustomException.operationFailed("주문 만료 시각 전입니다.");
    List<TransactWriteItem> tx = new ArrayList<>();
    String status = paid ? "PAID" : "CANCELLED";
    Map<String, String> names = new HashMap<>(Map.of("#status", "status"));
    Map<String, AttributeValue> values =
        new HashMap<>(Map.of(":next", s(status), ":now", n(now.toEpochMilli()), ":one", n(1)));
    String condition;
    if (paid || key != null) {
      condition = "#status = :confirming AND confirmKey = :key";
      values.put(":confirming", s("PAYMENT_CONFIRMING"));
      values.put(":key", s(key));
    } else if (manualCancel) {
      condition = "#status = :pending";
      values.put(":pending", s("PAYMENT_PENDING"));
    } else {
      condition = OrderDdbExpressions.CONDITION_LINE_PENDING_EXPIRED;
      names.put("#expiresAt", "expiresAt");
      values.put(":pending", s("PAYMENT_PENDING"));
    }
    tx.add(
        TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(orders)
                    .key(Map.of("id", s(id)))
                    .conditionExpression(condition)
                    .updateExpression(
                        "SET #status = :next, updatedAt = :now, "
                            + (paid ? "paidAt" : "cancelledAt")
                            + " = :now ADD ver :one")
                    .expressionAttributeNames(names)
                    .expressionAttributeValues(values)
                    .build())
            .build());
    for (OrderLine line : order.getLines()) {
      if (line.getTargetType() != OrderType.PRODUCT) continue;
      tx.add(stock(line, paid ? "CONSUME" : "RELEASE", now));
      tx.add(
          TransactWriteItem.builder()
              .update(
                  Update.builder()
                      .tableName(requireTable(reservations))
                      .key(Map.of("orderId", s(line.getReservationId())))
                      .conditionExpression(
                          "#status = :held AND productId = :product AND quantity = :qty")
                      .updateExpression(
                          paid
                              ? "SET #status = :next, updatedAt = :now REMOVE #ttl ADD ver :one"
                              : "SET #status = :next, updatedAt = :now, #ttl = :ttl ADD ver :one")
                      .expressionAttributeNames(Map.of("#status", "status", "#ttl", "ttl"))
                      .expressionAttributeValues(reservationFinishValues(line, paid, now))
                      .build())
              .build());
    }
    tx.add(summary(order, "paymentPendingCount", paid ? "paidCount" : "cancelledCount", now));
    tx.add(
        TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(orders)
                    .key(Map.of("id", s(OrderHistorySummary.ID_PREFIX + id)))
                    .conditionExpression("attribute_exists(id)")
                    .updateExpression("SET #status = :next, updatedAt = :now")
                    .expressionAttributeNames(Map.of("#status", "status"))
                    .expressionAttributeValues(
                        Map.of(":next", s(status), ":now", n(now.toEpochMilli())))
                    .build())
            .build());
    try {
      ddb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(tx).build());
    } catch (TransactionCanceledException e) {
      Order current = get(id).orElseThrow();
      if (paid
          && current.getStatus() == OrderStatus.PAID
          && Objects.equals(key, current.getConfirmKey())) return;
      if (!paid && current.getStatus() == OrderStatus.CANCELLED) return;
      throw e;
    }
  }

  private static Map<String, AttributeValue> reservationFinishValues(
      OrderLine line, boolean paid, Instant now) {
    Map<String, AttributeValue> values =
        new HashMap<>(
            Map.of(
                ":held",
                s("HELD"),
                ":next",
                s(paid ? "CONSUMED" : "RELEASED"),
                ":product",
                s(line.getInventoryId()),
                ":qty",
                n(line.getQuantity()),
                ":now",
                n(now.toEpochMilli()),
                ":one",
                n(1)));
    if (!paid) values.put(":ttl", n(now.plusSeconds(604800).getEpochSecond()));
    return values;
  }

  public void refunded(String id, String key, Instant now) {
    Order order = get(id).orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    if (order.getStatus() == OrderStatus.REFUNDED && Objects.equals(key, order.getIdempotencyKey()))
      return;
    if (order.getLines().isEmpty()
        || order.getStatus() != OrderStatus.REFUNDING
        || !Objects.equals(key, order.getIdempotencyKey()))
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    List<TransactWriteItem> tx = new ArrayList<>();
    tx.add(
        TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(orders)
                    .key(Map.of("id", s(id)))
                    .conditionExpression("#status = :refunding AND idempotencyKey = :key")
                    .updateExpression("SET #status = :refunded, updatedAt = :now ADD ver :one")
                    .expressionAttributeNames(Map.of("#status", "status"))
                    .expressionAttributeValues(
                        Map.of(
                            ":refunding",
                            s("REFUNDING"),
                            ":refunded",
                            s("REFUNDED"),
                            ":key",
                            s(key),
                            ":now",
                            n(now.toEpochMilli()),
                            ":one",
                            n(1)))
                    .build())
            .build());
    for (OrderLine line : order.getLines()) {
      if (line.getTargetType() != OrderType.PRODUCT) continue;
      tx.add(
          TransactWriteItem.builder()
              .update(
                  Update.builder()
                      .tableName(requireTable(inventory))
                      .key(Map.of("productId", s(line.getInventoryId())))
                      .conditionExpression("attribute_exists(productId)")
                      .updateExpression(
                          "SET availableQty = availableQty + :qty, totalQty = totalQty + :qty,"
                              + " updatedAt = :now ADD ver :one")
                      .expressionAttributeValues(
                          Map.of(
                              ":qty",
                              n(line.getQuantity()),
                              ":now",
                              n(now.toEpochMilli()),
                              ":one",
                              n(1)))
                      .build())
              .build());
      tx.add(
          TransactWriteItem.builder()
              .update(
                  Update.builder()
                      .tableName(requireTable(reservations))
                      .key(Map.of("orderId", s(line.getReservationId())))
                      .conditionExpression(
                          "#status = :consumed AND productId = :product AND quantity = :qty")
                      .updateExpression(
                          "SET #status = :refunded, updatedAt = :now, #ttl = :ttl ADD ver :one")
                      .expressionAttributeNames(Map.of("#status", "status", "#ttl", "ttl"))
                      .expressionAttributeValues(
                          Map.of(
                              ":consumed",
                              s("CONSUMED"),
                              ":refunded",
                              s("REFUNDED"),
                              ":product",
                              s(line.getInventoryId()),
                              ":qty",
                              n(line.getQuantity()),
                              ":now",
                              n(now.toEpochMilli()),
                              ":ttl",
                              n(now.plusSeconds(604800).getEpochSecond()),
                              ":one",
                              n(1)))
                      .build())
              .build());
    }
    tx.add(summary(order, "refundingCount", "refundedCount", now));
    tx.add(
        TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(orders)
                    .key(Map.of("id", s(OrderHistorySummary.ID_PREFIX + id)))
                    .conditionExpression("attribute_exists(id)")
                    .updateExpression("SET #status = :refunded, updatedAt = :now")
                    .expressionAttributeNames(Map.of("#status", "status"))
                    .expressionAttributeValues(
                        Map.of(":refunded", s("REFUNDED"), ":now", n(now.toEpochMilli())))
                    .build())
            .build());
    try {
      ddb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(tx).build());
    } catch (TransactionCanceledException exception) {
      Order current = get(id).orElseThrow();
      if (current.getStatus() == OrderStatus.REFUNDED
          && Objects.equals(key, current.getIdempotencyKey())) return;
      throw exception;
    }
  }

  private TransactWriteItem stock(OrderLine line, String action, Instant now) {
    boolean reserve = "RESERVE".equals(action), consume = "CONSUME".equals(action);
    String update =
        reserve
            ? "SET availableQty = availableQty - :qty, reservedQty = reservedQty + :qty, updatedAt"
                + " = :now ADD ver :one"
            : consume
                ? "SET totalQty = totalQty - :qty, reservedQty = reservedQty - :qty, updatedAt ="
                    + " :now ADD ver :one"
                : "SET availableQty = availableQty + :qty, reservedQty = reservedQty - :qty,"
                    + " updatedAt = :now ADD ver :one";
    return TransactWriteItem.builder()
        .update(
            Update.builder()
                .tableName(requireTable(inventory))
                .key(Map.of("productId", s(line.getInventoryId())))
                .conditionExpression(
                    "attribute_exists(productId) AND "
                        + (reserve ? "availableQty" : "reservedQty")
                        + " >= :qty"
                        + (consume ? " AND totalQty >= :qty" : ""))
                .updateExpression(update)
                .expressionAttributeValues(
                    Map.of(
                        ":qty", n(line.getQuantity()), ":now", n(now.toEpochMilli()), ":one", n(1)))
                .build())
        .build();
  }

  private TransactWriteItem summary(Order order, String previous, String next, Instant now) {
    Map<String, String> names = new HashMap<>(Map.of("#next", next));
    Map<String, AttributeValue> values =
        new HashMap<>(
            Map.of(
                ":one",
                n(1),
                ":zero",
                n(0),
                ":now",
                n(now.toEpochMilli()),
                ":sub",
                s(order.getOrderedSub())));
    String update =
        "SET userSub = if_not_exists(userSub, :sub), createdAt = if_not_exists(createdAt, :now),"
            + " updatedAt = :now, #next = if_not_exists(#next, :zero) + :one";
    if (previous == null) update += ", totalCount = if_not_exists(totalCount, :zero) + :one";
    else {
      names.put("#previous", previous);
      update += ", #previous = #previous - :one";
    }
    return TransactWriteItem.builder()
        .update(
            Update.builder()
                .tableName(orders)
                .key(Map.of("id", s(OrderSummary.idOf(order.getOrderedSub()))))
                .updateExpression(update)
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .build())
        .build();
  }

  private static TransactWriteItem put(
      String table, Map<String, AttributeValue> item, String condition) {
    return TransactWriteItem.builder()
        .put(Put.builder().tableName(table).item(item).conditionExpression(condition).build())
        .build();
  }

  private static String requireTable(String name) {
    if (name == null || name.isBlank())
      throw OrderCustomException.operationFailed("재고/예약 테이블 설정이 필요합니다.");
    return name;
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
