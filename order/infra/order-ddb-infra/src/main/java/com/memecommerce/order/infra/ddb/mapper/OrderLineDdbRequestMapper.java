package com.memecommerce.order.infra.ddb.mapper;

import com.memecommerce.common.contract.transaction.AtomicWrite;
import com.memecommerce.order.domain.entity.*;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.domain.exception.*;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.platform.aws.ddb.transaction.DdbAtomicWrite;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class OrderLineDdbRequestMapper {
  private OrderLineDdbRequestMapper() {}

  public static Map<String, AttributeValue> reservationFinishValues(
      OrderLine line,
      boolean paid,
      Instant now) {
    Map<String, AttributeValue> values =
        new HashMap<>(
            Map.of(
                OrderDdbTokens.VALUE_HELD,
                s("HELD"),
                OrderDdbTokens.VALUE_NEXT,
                s(paid ? "CONSUMED" : "RELEASED"),
                OrderDdbTokens.VALUE_PRODUCT,
                s(line.getInventoryId()),
                OrderDdbTokens.VALUE_QUANTITY,
                n(line.getQuantity()),
                OrderDdbTokens.VALUE_NOW,
                n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_ONE,
                n(1)));
    if (!paid) values.put(OrderDdbTokens.VALUE_TTL, n(now.plusSeconds(604800).getEpochSecond()));
    return values;
  }

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static TransactWriteItem summary(
      Order order,
      String previous,
      String next,
      Instant now,
      String configuredOrders) {
    Map<String, String> names = new HashMap<>(Map.of(OrderDdbTokens.NAME_NEXT, next));
    Map<String, AttributeValue> values =
        new HashMap<>(
            Map.of(
                OrderDdbTokens.VALUE_ONE,
                n(1),
                OrderDdbTokens.VALUE_ZERO,
                n(0),
                OrderDdbTokens.VALUE_NOW,
                n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_SUB,
                s(order.getOrderedSub())));
    String update =
        OrderDdbExpressions.UPDATE_SUMMARY
            + OrderDdbExpressions.CONDITION_SUMMARY;
    if (previous == null) update += OrderDdbExpressions.CONDITION_SUMMARY_2;
    else {
      names.put(OrderDdbTokens.NAME_PREVIOUS, previous);
      update += OrderDdbExpressions.CONDITION_SUMMARY_3;
    }
    return TransactWriteItem.builder()
        .update(
            Update.builder()
                .tableName(configuredOrders)
                .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(order.getOrderedSub()))))
                .updateExpression(update)
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .build())
        .build();
  }

  public static TransactWriteItem put(String table, Map<String, AttributeValue> item, String condition) {
    return TransactWriteItem.builder()
        .put(Put.builder().tableName(table).item(item).conditionExpression(condition).build())
        .build();
  }

  public static String requireTable(String name) {
    if (name == null || name.isBlank())
      throw OrderCustomException.operationFailed("재고/예약 테이블 설정이 필요합니다.");
    return name;
  }

  public static String reservationsFor(
      Order order,
      String configuredAlternateReservations,
      String configuredReservations) {
    return "BURST".equals(order.getStorageScope()) && configuredAlternateReservations != null
        ? configuredAlternateReservations : configuredReservations;
  }

  public static GetItemRequest getOrder(String configuredOrders, String id) {
    return GetItemRequest.builder()
                .tableName(configuredOrders)
                .key(Map.of(OrderDdbSchema.FIELD_ID, s(id)))
                .consistentRead(true)
                .build();
  }

  public static GetItemRequest getCampaign(String configuredCampaignTable, String campaignId) {
    return GetItemRequest.builder().tableName(configuredCampaignTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s("CAMPAIGN#" + campaignId))).consistentRead(true).build();
  }

  public static TransactWriteItem campaignOpenGuard(String configuredCampaignTable, String campaignId) {
    return TransactWriteItem.builder().conditionCheck(ConditionCheck.builder()
          .tableName(configuredCampaignTable).key(Map.of(OrderDdbSchema.FIELD_ID, s("CAMPAIGN#" + campaignId)))
          .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE)
          .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_CLOSED, s("CLOSED"))).build()).build();
  }

  public static TransactWriteItem buyerOrderLimitIncrement(
      String configuredOrders,
      String campaignId,
      Order order,
      int maxOrdersPerBuyer) {
    return TransactWriteItem.builder().update(Update.builder().tableName(configuredOrders)
          .key(Map.of(OrderDdbSchema.FIELD_ID, s(burstLimitId((campaignId == null ? "" : campaignId + "#") + order.getLines().get(0).getTargetId(), order.getOrderedSub()))))
          .updateExpression(OrderDdbExpressions.UPDATE_PREPARE)
          .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_2)
          .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_COUNT, OrderDdbSchema.FIELD_BURST_ORDER_COUNT, OrderDdbTokens.NAME_KIND, OrderDdbSchema.FIELD_ITEM_TYPE))
          .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_ONE, n(1), OrderDdbTokens.VALUE_LIMIT, n(maxOrdersPerBuyer), OrderDdbTokens.VALUE_KIND, s("BURST_ORDER_LIMIT")))
          .build()).build();
  }

  public static TransactWriteItemsRequest prepareTransaction(List<TransactWriteItem> tx) {
    return TransactWriteItemsRequest.builder().transactItems(tx).build();
  }

  public static UpdateItemRequest buildClaimPaymentUpdateItem(
      String configuredOrders,
      String id,
      Map<String,String> names,
      Map<String,AttributeValue> values) {
    return UpdateItemRequest.builder()
              .tableName(configuredOrders)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(id)))
              .conditionExpression(
                  OrderDdbExpressions.CONDITION_CLAIM_PAYMENT
                      + OrderDdbExpressions.CONDITION_LINE_PENDING_ACTIVE
                      + ")")
              .updateExpression(
                  OrderDdbExpressions.UPDATE_CLAIM_PAYMENT
                      + OrderDdbExpressions.CONDITION_CLAIM_PAYMENT_2
                      + OrderDdbExpressions.CONDITION_CLAIM_PAYMENT_3)
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .build();
  }

  public static TransactWriteItem finishOrderUpdate(
      String configuredOrders,
      String id,
      String condition,
      boolean paid,
      Map<String,String> names,
      Map<String,AttributeValue> values) {
    return TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(configuredOrders)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, s(id)))
                    .conditionExpression(condition)
                    .updateExpression(
                        OrderDdbExpressions.UPDATE_FINISH
                            + (paid ? OrderDdbSchema.FIELD_PAID_AT : OrderDdbSchema.FIELD_CANCELLED_AT)
                            + OrderDdbExpressions.CONDITION_FINISH)
                    .expressionAttributeNames(names)
                    .expressionAttributeValues(values)
                    .build())
            .build();
  }

  public static TransactWriteItem finishReservationUpdate(
      String configuredAlternateReservations,
      String configuredReservations,
      Order order,
      OrderLine line,
      boolean paid,
      Instant now) {
    return TransactWriteItem.builder()
              .update(
                  Update.builder()
                      .tableName(requireTable(reservationsFor(order, configuredAlternateReservations, configuredReservations)))
                      .key(Map.of(OrderDdbSchema.FIELD_ORDER_ID, s(line.getReservationId())))
                      .conditionExpression(
                          OrderDdbExpressions.CONDITION_FINISH_2)
                      .updateExpression(
                          paid
                              ? OrderDdbExpressions.UPDATE_FINISH_2
                              : OrderDdbExpressions.UPDATE_FINISH_3)
                      .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS, OrderDdbTokens.NAME_TTL, OrderDdbSchema.FIELD_TTL))
                      .expressionAttributeValues(reservationFinishValues(line, paid, now))
                      .build())
              .build();
  }

  public static TransactWriteItem finishHistoryUpdate(
      String configuredOrders,
      String id,
      String status,
      Instant now) {
    return TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(configuredOrders)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + id)))
                    .conditionExpression(OrderDdbExpressions.CONDITION_MARK_EXPIRY_DONE)
                    .updateExpression(OrderDdbExpressions.UPDATE_FINISH_4)
                    .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
                    .expressionAttributeValues(
                        Map.of(OrderDdbTokens.VALUE_NEXT, s(status), OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
                    .build())
            .build();
  }

  public static TransactWriteItemsRequest finishTransaction(List<TransactWriteItem> tx) {
    return TransactWriteItemsRequest.builder().transactItems(tx).build();
  }

  public static TransactWriteItem refundOrderUpdate(
      String configuredOrders,
      String id,
      String key,
      Instant now) {
    return TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(configuredOrders)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, s(id)))
                    .conditionExpression(OrderDdbExpressions.CONDITION_REFUNDED)
                    .updateExpression(OrderDdbExpressions.UPDATE_REFUNDED)
                    .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
                    .expressionAttributeValues(
                        Map.of(
                            OrderDdbTokens.VALUE_REFUNDING,
                            s("REFUNDING"),
                            OrderDdbTokens.VALUE_REFUNDED,
                            s("REFUNDED"),
                            OrderDdbTokens.VALUE_KEY,
                            s(key),
                            OrderDdbTokens.VALUE_NOW,
                            n(now.toEpochMilli()),
                            OrderDdbTokens.VALUE_ONE,
                            n(1)))
                    .build())
            .build();
  }

  public static TransactWriteItem refundReservationUpdate(
      String configuredAlternateReservations,
      String configuredReservations,
      Order order,
      OrderLine line,
      Instant now) {
    return TransactWriteItem.builder()
              .update(
                  Update.builder()
                      .tableName(requireTable(reservationsFor(order, configuredAlternateReservations, configuredReservations)))
                      .key(Map.of(OrderDdbSchema.FIELD_ORDER_ID, s(line.getReservationId())))
                      .conditionExpression(
                          OrderDdbExpressions.CONDITION_REFUNDED_2)
                      .updateExpression(
                          OrderDdbExpressions.UPDATE_REFUNDED_2)
                      .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS, OrderDdbTokens.NAME_TTL, OrderDdbSchema.FIELD_TTL))
                      .expressionAttributeValues(
                          Map.of(
                              OrderDdbTokens.VALUE_CONSUMED,
                              s("CONSUMED"),
                              OrderDdbTokens.VALUE_REFUNDED,
                              s("REFUNDED"),
                              OrderDdbTokens.VALUE_PRODUCT,
                              s(line.getInventoryId()),
                              OrderDdbTokens.VALUE_QUANTITY,
                              n(line.getQuantity()),
                              OrderDdbTokens.VALUE_NOW,
                              n(now.toEpochMilli()),
                              OrderDdbTokens.VALUE_TTL,
                              n(now.plusSeconds(604800).getEpochSecond()),
                              OrderDdbTokens.VALUE_ONE,
                              n(1)))
                      .build())
              .build();
  }

  public static TransactWriteItem refundHistoryUpdate(String configuredOrders, String id, Instant now) {
    return TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(configuredOrders)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + id)))
                    .conditionExpression(OrderDdbExpressions.CONDITION_MARK_EXPIRY_DONE)
                    .updateExpression(OrderDdbExpressions.UPDATE_REFUNDED_3)
                    .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
                    .expressionAttributeValues(
                        Map.of(OrderDdbTokens.VALUE_REFUNDED, s("REFUNDED"), OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
                    .build())
            .build();
  }

  public static TransactWriteItemsRequest refundTransaction(List<TransactWriteItem> tx) {
    return TransactWriteItemsRequest.builder().transactItems(tx).build();
  }

  public static String burstLimitId(String productId, String sub) {
    var encoder = Base64.getUrlEncoder().withoutPadding();
    return "BURST_LIMIT#" + encoder.encodeToString(productId.getBytes(StandardCharsets.UTF_8))
        + "#" + encoder.encodeToString(sub.getBytes(StandardCharsets.UTF_8));
  }

  public static TransactWriteItemsRequest prepareOrder(Order order, int maxOrdersPerBuyer,
      List<AtomicWrite> writes, String configuredOrders, String configuredOutbox, String configuredReservations, String configuredCampaignTable, String configuredAlternateReservations) {
    List<TransactWriteItem> tx = new ArrayList<>();
    String campaignId = order.getCampaignId();
    if (maxOrdersPerBuyer > 0 && configuredCampaignTable != null && campaignId != null) {
      tx.add(campaignOpenGuard(configuredCampaignTable, campaignId));
    }
    // 1) 사용자별 주문 한도는 주문·재고 예약과 함께 원자적으로 반영한다.
    int buyerLimitIndex = tx.size();
    if (maxOrdersPerBuyer > 0) {
      tx.add(buyerOrderLimitIncrement(configuredOrders, campaignId, order, maxOrdersPerBuyer));
    }
    var orderItem = OrderItemMapper.toItem(order);
    if (maxOrdersPerBuyer > 0) {
      orderItem.put(OrderDdbSchema.FIELD_STORAGE_SCOPE, s("BURST"));
      if (campaignId != null) orderItem.put(OrderDdbSchema.FIELD_CAMPAIGN_ID, s(campaignId));
    }
    tx.add(put(configuredOrders, orderItem, OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD));
    tx.addAll(DdbAtomicWrite.items(writes));
    Instant now = order.getCreatedAt();
    for (OrderLine line : order.getLines()) {
      if (line.getTargetType() != OrderType.PRODUCT) continue;

      Map<String, AttributeValue> hold = new HashMap<>();
      if (campaignId != null) hold.put(OrderDdbSchema.FIELD_CAMPAIGN_ID, s(campaignId));
      hold.put(OrderDdbSchema.FIELD_ORDER_ID, s(line.getReservationId()));
      hold.put(OrderDdbSchema.FIELD_PARENT_ORDER_ID, s(order.getId()));
      hold.put(OrderDdbSchema.FIELD_PRODUCT_ID, s(line.getInventoryId()));
      hold.put(OrderDdbSchema.FIELD_BASE_PRODUCT_ID, s(line.getTargetId()));
      if (line.getTargetItemColor() != null) {
        hold.put(OrderDdbSchema.FIELD_TARGET_ITEM_COLOR, s(line.getTargetItemColor()));
        hold.put(OrderDdbSchema.FIELD_TARGET_ITEM_SIZE, s(line.getTargetItemSize()));
      }
      hold.put(OrderDdbSchema.FIELD_QUANTITY, n(line.getQuantity()));
      hold.put(OrderDdbSchema.FIELD_STATUS, s("HELD"));
      hold.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
      hold.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));
      // 주문 만료 이벤트가 예약을 함께 해제한다. 개별 예약 만료 GSI에는 올리지 않는다.
      hold.put(OrderDdbSchema.FIELD_ORDER_EXPIRES_AT, n(order.getExpiresAt().toEpochMilli()));
      // HELD 상태에서는 TTL로 삭제하지 않는다. 해제/소비 완료 후에만 정리한다.
      hold.put(OrderDdbSchema.FIELD_VER, n(1));
      hold.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(order.getOrderedSub()));
      hold.put(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, s(order.getIdempotencyKey()));
      tx.add(put(requireTable(reservationsFor(order, configuredAlternateReservations, configuredReservations)), hold, OrderDdbExpressions.CONDITION_PREPARE_ORDER_2));
    }
    Map<String, AttributeValue> event = new HashMap<>();
    event.put(OrderDdbSchema.FIELD_ID, s("ORDER_EXPIRE#" + order.getId()));
    event.put(OrderDdbSchema.FIELD_ORDER_ID, s(order.getId()));
    event.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_ORDER_EXPIRE));
    event.put(OrderDdbSchema.FIELD_STATUS, s("PENDING"));
    event.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    event.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    event.put(OrderDdbSchema.FIELD_EXPIRES_AT, n(order.getExpiresAt().toEpochMilli()));
    tx.add(put(configuredOutbox, event, OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD));
    tx.add(summary(order, null, OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT, now, configuredOrders));
    Map<String, AttributeValue> history = new HashMap<>(orderItem);
    history.put(OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + order.getId()));
    tx.add(put(configuredOrders, history, OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD));
    return prepareTransaction(tx);
  }

  public static UpdateItemRequest claimPayment(
      String id,
      String sub,
      String key,
      String paymentKey,
      String provider,
      String currency,
      Instant now,
      String configuredOrders) {
    Map<String, String> names = Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS, OrderDdbTokens.NAME_EXPIRES_AT, OrderDdbSchema.FIELD_EXPIRES_AT);
    Map<String, AttributeValue> values =
        new HashMap<>(
            Map.of(
                OrderDdbTokens.VALUE_PENDING,
                s("PAYMENT_PENDING"),
                OrderDdbTokens.VALUE_CONFIRMING,
                s("PAYMENT_CONFIRMING"),
                OrderDdbTokens.VALUE_NOW,
                n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_SUB,
                s(sub),
                OrderDdbTokens.VALUE_KEY,
                s(key),
                OrderDdbTokens.VALUE_PAYMENT_KEY,
                s(paymentKey),
                OrderDdbTokens.VALUE_PROVIDER,
                s(provider),
                OrderDdbTokens.VALUE_CURRENCY,
                s(currency),
                OrderDdbTokens.VALUE_ONE,
                n(1)));
    return buildClaimPaymentUpdateItem(configuredOrders, id, names, values);
  }

  public static TransactWriteItemsRequest finishOrder(
      Order order,
      String id,
      boolean paid,
      String key,
      Instant now,
      boolean manualCancel,
      List<AtomicWrite> writes,
      String status,
      String configuredOrders,
      String configuredOutbox,
      String configuredReservations,
      String configuredCampaignTable,
      String configuredAlternateReservations) {
    List<TransactWriteItem> tx = new ArrayList<>();
    Map<String, String> names = new HashMap<>(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS));
    Map<String, AttributeValue> values =
        new HashMap<>(Map.of(OrderDdbTokens.VALUE_NEXT, s(status), OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()), OrderDdbTokens.VALUE_ONE, n(1)));
    String condition;
    if (paid || key != null) {
      condition = OrderDdbExpressions.CONDITION_FINISH_ORDER;
      values.put(OrderDdbTokens.VALUE_CONFIRMING, s("PAYMENT_CONFIRMING"));
      values.put(OrderDdbTokens.VALUE_KEY, s(key));
    } else if (manualCancel) {
      condition = OrderDdbExpressions.CONDITION_FINISH_ORDER_2;
      values.put(OrderDdbTokens.VALUE_PENDING, s("PAYMENT_PENDING"));
    } else {
      condition = OrderDdbExpressions.CONDITION_LINE_PENDING_EXPIRED;
      names.put(OrderDdbTokens.NAME_EXPIRES_AT, OrderDdbSchema.FIELD_EXPIRES_AT);
      values.put(OrderDdbTokens.VALUE_PENDING, s("PAYMENT_PENDING"));
    }
    tx.add(
        finishOrderUpdate(configuredOrders, id, condition, paid, names, values));
    tx.addAll(DdbAtomicWrite.items(writes));
    for (OrderLine line : order.getLines()) {
      if (line.getTargetType() != OrderType.PRODUCT) continue;

      tx.add(
          finishReservationUpdate(configuredAlternateReservations, configuredReservations, order, line, paid, now));
    }
    tx.add(summary(order, OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT, paid ? OrderDdbSchema.FIELD_PAID_COUNT : OrderDdbSchema.FIELD_CANCELLED_COUNT, now, configuredOrders));
    tx.add(
        finishHistoryUpdate(configuredOrders, id, status, now));
    return finishTransaction(tx);
  }

  public static TransactWriteItemsRequest refundOrder(
      Order order,
      String id,
      String key,
      Instant now,
      List<AtomicWrite> writes,
      String configuredOrders,
      String configuredOutbox,
      String configuredReservations,
      String configuredCampaignTable,
      String configuredAlternateReservations) {
    List<TransactWriteItem> tx = new ArrayList<>();
    tx.add(
        refundOrderUpdate(configuredOrders, id, key, now));
    tx.addAll(DdbAtomicWrite.items(writes));
    for (OrderLine line : order.getLines()) {
      if (line.getTargetType() != OrderType.PRODUCT) continue;
      tx.add(
          refundReservationUpdate(configuredAlternateReservations, configuredReservations, order, line, now));
    }
    tx.add(summary(order, OrderDdbSchema.FIELD_REFUNDING_COUNT, OrderDdbSchema.FIELD_REFUNDED_COUNT, now, configuredOrders));
    tx.add(
        refundHistoryUpdate(configuredOrders, id, now));
    return refundTransaction(tx);
  }
}
