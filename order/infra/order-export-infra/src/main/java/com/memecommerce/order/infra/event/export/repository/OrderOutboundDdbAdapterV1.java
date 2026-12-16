package com.memecommerce.order.infra.event.export.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.event.export.mapper.OrderOutboundDdbRequestMapper;
import com.memecommerce.order.infra.event.export.validator.OrderOutboundValidator;
import com.memecommerce.order.port.export.usecase.command.CompleteRefundOrderCommand;
import com.memecommerce.order.port.export.usecase.command.PatchItemOwnerNicknameCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentPaymentPendingOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutRefundRequestedOrderOutboxCommand;
import com.memecommerce.order.port.service.OrderLineServiceV1;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class OrderOutboundDdbAdapterV1 {

  private final DynamoDbClient dynamoDbClient;
  private final OrderLineServiceV1 lineService;
  private final String orderTable;
  private final String outboxTable;
  private final OrderOutboundValidator validator;

  public OrderOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable,
      OrderOutboundValidator validator) {
    this(dynamoDbClient, orderTable, outboxTable, validator, null);
  }

  public OrderOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable,
      OrderOutboundValidator validator,
      OrderLineServiceV1 lineService) {
    this.lineService = lineService;
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public void putOutboxRequested(PutPaymentConfirmedOrderOutboxCommand command, Instant now) {
    validator.validatePaymentConfirmedOutbox(command, now);

    PutItemRequest put =
        OrderOutboundDdbRequestMapper.buildPutOutboxRequestedPutItem(this.outboxTable, command, now);

    try {
      dynamoDbClient.putItem(put);
    } catch (ConditionalCheckFailedException ccfe) {
      return;
    }
  }

  public void putPaymentPendingOutbox(
      PutPaymentPaymentPendingOrderOutboxCommand command, Instant now) {
    PutItemRequest put =
        OrderOutboundDdbRequestMapper.buildPutPaymentPendingOutboxPutItem(this.outboxTable, command, now);

    try {
      dynamoDbClient.putItem(put);
    } catch (ConditionalCheckFailedException ignored) {
      return;
    }
  }

  public Order putRefundRequestedOutbox(PutRefundRequestedOrderOutboxCommand command, Instant now) {
    Order order =
        findLatestPaidByTarget(command.getTargetType(), command.getTargetId())
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    if (OrderStatus.REFUNDING == order.getStatus() || OrderStatus.REFUNDED == order.getStatus()) {
      if (!command.getIdempotencyKey().equals(order.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
      }
      return order;
    }

    String outboxId =
        OrderOutboxType.TYPE_REFUND_REQUESTED.getCode()
            + OrderDdbSchema.OUTBOX_ID_DELIMITER
            + order.getId();

    try {
      dynamoDbClient.transactWriteItems(
          OrderOutboundDdbRequestMapper.buildPutRefundRequestedOutboxTransactWriteItems(
              this.orderTable,
              order,
              command,
              now,
              this.outboxTable,
              outboxId));
      return findById(order.getId())
          .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    } catch (TransactionCanceledException exception) {
      Order latest =
          findById(order.getId())
              .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
      if ((OrderStatus.REFUNDING == latest.getStatus()
              || OrderStatus.REFUNDED == latest.getStatus())
          && command.getIdempotencyKey().equals(latest.getIdempotencyKey())) {
        return latest;
      }
      if (OrderStatus.REFUNDING == latest.getStatus()
          || OrderStatus.REFUNDED == latest.getStatus()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public Optional<Order> findById(String id) {
    validator.validateFindById(id);

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                OrderOutboundDdbRequestMapper.buildFindByIdGetItem(this.orderTable, id))
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(item));
  }

  public void completeRefund(CompleteRefundOrderCommand command, Instant now) {
    Order lineOrder =
        findById(command.getOrderId())
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    if (!lineOrder.getLines().isEmpty()) {
      lineService.refunded(command.getOrderId(), command.getIdempotencyKey(), now);
      return;
    }
    Order before =
        findById(command.getOrderId())
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    if (before.getStatus() == OrderStatus.REFUNDED
        && command.getIdempotencyKey().equals(before.getIdempotencyKey())) {
      return;
    }

    try {
      dynamoDbClient.transactWriteItems(
          OrderOutboundDdbRequestMapper.buildCompleteRefundTransactWriteItems(
              this.orderTable,
              command,
              now,
              before));
    } catch (TransactionCanceledException | ConditionalCheckFailedException ex) {
      Order current =
          findById(command.getOrderId())
              .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
      if (current.getStatus() == OrderStatus.REFUNDED
          && command.getIdempotencyKey().equals(current.getIdempotencyKey())) {
        return;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void patchItemOwnerNickname(PatchItemOwnerNicknameCommand command, Instant now) {
    validator.validatePatchItemOwnerNickname(command, now);

    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryResponse response = dynamoDbClient.query(OrderOutboundDdbRequestMapper.buildPatchItemOwnerNicknameQuery(
          this.orderTable,
          command,
          lastEvaluatedKey));
      for (Map<String, AttributeValue> item : response.items()) {
        AttributeValue id = item.get(OrderDdbSchema.FIELD_ID);
        if (id == null || id.s() == null || id.s().isBlank()) {
          continue;
        }
        updateItemOwnerNickname(id.s(), command.getItemOwnerNickname(), now);
      }
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
  }

  private void updateItemOwnerNickname(String orderId, String itemOwnerNickname, Instant now) {
    dynamoDbClient.updateItem(
        OrderOutboundDdbRequestMapper.buildUpdateItemOwnerNicknameUpdateItem(
            this.orderTable,
            orderId,
            itemOwnerNickname,
            now));
  }

  public boolean hasPurchasedCatalogItem(
      String orderedSub, String targetItemId, String currentOrderId) {
    validator.validatePurchasedCatalogItemQuery(orderedSub, targetItemId, currentOrderId);

    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryResponse response = dynamoDbClient.query(OrderOutboundDdbRequestMapper.buildHasPurchasedCatalogItemQuery(
          this.orderTable,
          orderedSub,
          targetItemId,
          currentOrderId,
          exclusiveStartKey));
      if (response.count() > 0) {
        return true;
      }
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return false;
  }

  private Optional<Order> findLatestPaidByTarget(String targetType, String targetId) {
    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryResponse response = dynamoDbClient.query(OrderOutboundDdbRequestMapper.buildFindLatestPaidByTargetQuery(
          this.orderTable,
          targetId,
          targetType,
          exclusiveStartKey));
      if (response.items() != null && !response.items().isEmpty()) {
        return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
      }
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return Optional.empty();
  }

  public long countPaidByTargetIdUntil(String targetId, Instant paidUntil) {
    validator.validateProductPaidUntil(targetId, paidUntil);

    long count = 0L;
    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryResponse response = dynamoDbClient.query(OrderOutboundDdbRequestMapper.buildCountPaidByTargetIdUntilQuery(
          this.orderTable,
          targetId,
          paidUntil,
          exclusiveStartKey));
      count += response.count();
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return count;
  }

  public long countPaidByTargetIdOnDate(String targetId, LocalDate aggregationDate) {
    if (targetId == null || targetId.isBlank() || aggregationDate == null) {
      return 0L;
    }

    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                OrderOutboundDdbRequestMapper.buildCountPaidByTargetIdOnDateGetItem(
                    this.orderTable,
                    targetId,
                    aggregationDate))
            .item();

    if (item == null || item.isEmpty()) {
      return 0L;
    }

    AttributeValue paidCount = item.get(OrderDdbSchema.FIELD_PAID_COUNT);
    if (paidCount == null || paidCount.n() == null || paidCount.n().isBlank()) {
      return 0L;
    }
    return Long.parseLong(paidCount.n());
  }

  public Optional<OrderSummary> findSummaryBySub(String sub) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                OrderOutboundDdbRequestMapper.buildFindSummaryBySubGetItem(this.orderTable, sub))
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(toOrderSummary(item));
  }

  public List<OrderHistorySummary> findRecentHistorySummariesBySub(String sub, int limit) {
    if (limit <= 0) {
      return List.of();
    }

    List<OrderHistorySummary> histories = new ArrayList<>();
    Map<String, AttributeValue> exclusiveStartKey = null;

    do {
      QueryResponse response = dynamoDbClient.query(OrderOutboundDdbRequestMapper.buildFindRecentHistorySummariesBySubQuery(
          this.orderTable,
          sub,
          limit,
          exclusiveStartKey));
      if (response.items() != null && !response.items().isEmpty()) {
        response.items().stream()
            .map(OrderOutboundDdbAdapterV1::toOrderHistorySummary)
            .limit(limit - histories.size())
            .forEach(histories::add);
      }

      exclusiveStartKey = response.lastEvaluatedKey();
    } while (histories.size() < limit && exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return List.copyOf(histories);
  }

  public static Map<String, AttributeValue> paymentConfirmedOutboxItem(
      PutPaymentConfirmedOrderOutboxCommand command,
      Instant now) {
    return OrderOutboundDdbRequestMapper.paymentConfirmedOutboxItem(command, now);
  }

  public static Map<String, AttributeValue> paymentPendingOutboxItem(
      PutPaymentPaymentPendingOrderOutboxCommand command,
      Instant now) {
    return OrderOutboundDdbRequestMapper.paymentPendingOutboxItem(command, now);
  }

  private static OrderSummary toOrderSummary(Map<String, AttributeValue> item) {
    return OrderSummary.builder()
        .id(stringValue(item, OrderDdbSchema.FIELD_ID))
        .userSub(stringValue(item, OrderDdbSchema.FIELD_USER_SUB))
        .totalCount(intValue(item, OrderDdbSchema.FIELD_TOTAL_COUNT))
        .prepareCount(intValue(item, OrderDdbSchema.FIELD_PREPARE_COUNT))
        .paymentPendingCount(intValue(item, OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .paidCount(intValue(item, OrderDdbSchema.FIELD_PAID_COUNT))
        .shippingCount(intValue(item, OrderDdbSchema.FIELD_SHIPPING_COUNT))
        .completedCount(intValue(item, OrderDdbSchema.FIELD_COMPLETED_COUNT))
        .rejectedCount(intValue(item, OrderDdbSchema.FIELD_REJECTED_COUNT))
        .refundingCount(intValue(item, OrderDdbSchema.FIELD_REFUNDING_COUNT))
        .cancelledCount(intValue(item, OrderDdbSchema.FIELD_CANCELLED_COUNT))
        .refundedCount(intValue(item, OrderDdbSchema.FIELD_REFUNDED_COUNT))
        .deletedCount(intValue(item, OrderDdbSchema.FIELD_DELETED_COUNT))
        .createdAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static OrderHistorySummary toOrderHistorySummary(Map<String, AttributeValue> item) {
    return OrderHistorySummary.builder()
        .id(stringValue(item, OrderDdbSchema.FIELD_ID))
        .orderedSub(stringValue(item, OrderDdbSchema.FIELD_ORDERED_SUB))
        .orderType(OrderType.from(stringValue(item, OrderDdbSchema.FIELD_ORDER_TYPE)))
        .targetId(stringValue(item, OrderDdbSchema.FIELD_TARGET_ID))
        .itemName(stringValue(item, OrderDdbSchema.FIELD_ITEM_NAME))
        .itemCoverImageKey(stringValue(item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY))
        .status(OrderStatus.from(stringValue(item, OrderDdbSchema.FIELD_STATUS)))
        .totalPrice(decimalValue(item, OrderDdbSchema.FIELD_TOTAL_PRICE))
        .quantity(longValue(item, OrderDdbSchema.FIELD_QUANTITY))
        .createdAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_CREATED_AT))
        .paidAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_PAID_AT))
        .updatedAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return value == null || value.isBlank() ? null : value;
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  private static int intValue(Map<String, AttributeValue> item, String fieldName) {
    Long value = longValue(item, fieldName);
    return value == null ? 0 : Math.toIntExact(value);
  }

  private static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  private static Instant instantEpochMillisValue(
      Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  public void claimLinePayment(
      String id,
      String sub,
      String key,
      String paymentKey,
      String provider,
      String currency,
      Instant now) {
    lineService.claimPayment(id, sub, key, paymentKey, provider, currency, now);
  }

  public void failLinePayment(String id, String key, Instant now) {
    lineService.failed(id, key, now);
  }

  public void completeLinePayment(String id, String key, Instant now) {
    lineService.paid(id, key, now);
  }
}
