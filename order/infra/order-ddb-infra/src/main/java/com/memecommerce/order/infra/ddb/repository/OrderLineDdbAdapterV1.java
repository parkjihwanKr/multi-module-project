package com.memecommerce.order.infra.ddb.repository;

import com.memecommerce.common.contract.transaction.AtomicWrite;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.mapper.OrderLineDdbRequestMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.platform.aws.ddb.transaction.DdbAtomicWrite;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public final class OrderLineDdbAdapterV1 {
  private final DynamoDbClient ddb;
  private final String orders;
  private final String outbox;
  private final String reservations;
  private final String campaignTable;
  private final String alternateReservations;

  public OrderLineDdbAdapterV1(DynamoDbClient ddb, String orders, String outbox, String reservations) {
    this(ddb, orders, outbox, reservations, null);
  }
  public OrderLineDdbAdapterV1(DynamoDbClient ddb, String orders, String outbox,
      String reservations, String campaignTable) {
    this(ddb, orders, outbox, reservations, campaignTable, null);
  }

  public OrderLineDdbAdapterV1(DynamoDbClient ddb, String orders, String outbox,
      String reservations, String campaignTable, String alternateReservations) {
    this.ddb = Objects.requireNonNull(ddb);
    this.orders = Objects.requireNonNull(orders);
    this.outbox = Objects.requireNonNull(outbox);
    this.reservations = reservations;
    this.campaignTable = campaignTable;
    this.alternateReservations = alternateReservations;
  }

  public Optional<Order> get(String id) {
    Map<String, AttributeValue> item = read(id);
    return item.isEmpty() ? Optional.empty() : Optional.of(OrderItemMapper.toDomain(item));
  }

  private Map<String, AttributeValue> read(String id) {
    return ddb.getItem(
            OrderLineDdbRequestMapper.getOrder(this.orders, id))
        .item();
  }

  public Order prepare(Order order, List<AtomicWrite> writes) {
    return prepare(order, 0, writes);
  }

  public void validateCampaign(String campaignId) {
    if (campaignTable == null || campaignId == null || campaignId.isBlank())
      throw OrderCustomException.operationFailed("타임세일 행사 저장소와 행사 ID 설정이 필요합니다.");
    var state = ddb.getItem(
        OrderLineDdbRequestMapper.getCampaign(this.campaignTable, campaignId)).item();
    if ("CLOSED".equals(state.getOrDefault(OrderDdbSchema.FIELD_CAMPAIGN_STATUS, OrderLineDdbRequestMapper.s("")).s()))
      throw OrderCustomException.invalidArgument("재고 소진 또는 종료된 타임세일입니다.");
  }

  public Order prepareBurst(Order order, int maxOrdersPerBuyer, List<AtomicWrite> writes) {
    if (maxOrdersPerBuyer < 1 || order.getLines().size() != 1
        || order.getLines().get(0).getTargetType() != OrderType.PRODUCT)
      throw OrderCustomException.invalidArgument("타임세일 주문 조건이 올바르지 않습니다.");
    return prepare(order, maxOrdersPerBuyer, writes);
  }

  public static String burstLimitId(String productId, String sub) {
    return OrderLineDdbRequestMapper.burstLimitId(productId, sub);
  }

  private Order prepare(Order order, int maxOrdersPerBuyer, List<AtomicWrite> writes) {
    if (order.getLines().isEmpty() || order.getLines().size() > 20)
      throw OrderCustomException.invalidArgument("주문 항목은 1개 이상 20개 이하여야 합니다.");
    var request = OrderLineDdbRequestMapper.prepareOrder(
        order,
        maxOrdersPerBuyer,
        writes,
        this.orders,
        this.outbox,
        this.reservations,
        this.campaignTable,
        this.alternateReservations);
    var tx = request.transactItems();
    int buyerLimitIndex = maxOrdersPerBuyer > 0 && campaignTable != null && order.getCampaignId() != null ? 1 : 0;
    try {
      ddb.transactWriteItems(request);
      return order;
    } catch (TransactionCanceledException e) {
      Optional<Order> existing = get(order.getId());
      if (existing.isPresent() && sameOrder(existing.get(), order)) return existing.get();
      if (maxOrdersPerBuyer > 0 && e.cancellationReasons() != null
          && e.cancellationReasons().size() > buyerLimitIndex
          && "ConditionalCheckFailed".equals(e.cancellationReasons().get(buyerLimitIndex).code()))
        throw new OrderCustomException(OrderExceptionCode.BURST_ORDER_LIMIT_EXCEEDED);
      if (contributionConditionFailed(tx, e, writes))
        throw new OrderCustomException(OrderExceptionCode.OUT_OF_STOCK);
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private boolean contributionConditionFailed(List<TransactWriteItem> tx,
      TransactionCanceledException exception, List<AtomicWrite> writes) {
    List<CancellationReason> reasons = exception.cancellationReasons();
    if (reasons == null || reasons.size() != tx.size()) return false;
    for (TransactWriteItem write : DdbAtomicWrite.items(writes)) {
      int index = tx.indexOf(write);
      if (index >= 0 && "ConditionalCheckFailed".equals(reasons.get(index).code())) return true;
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
    try {
      ddb.updateItem(OrderLineDdbRequestMapper.claimPayment(
          id,
          sub,
          key,
          paymentKey,
          provider,
          currency,
          now,
          this.orders));
    } catch (ConditionalCheckFailedException e) {
      Map<String, AttributeValue> current = read(id);
      if (OrderLineDdbRequestMapper.s(sub).equals(current.get(OrderDdbSchema.FIELD_ORDERED_SUB))
          && OrderLineDdbRequestMapper.s(key).equals(current.get(OrderDdbSchema.FIELD_CONFIRM_KEY))
          && OrderLineDdbRequestMapper.s(paymentKey).equals(current.get(OrderDdbSchema.FIELD_CONFIRM_PAYMENT_KEY))
          && OrderLineDdbRequestMapper.s(provider).equals(current.get(OrderDdbSchema.FIELD_CONFIRM_PROVIDER))
          && OrderLineDdbRequestMapper.s(currency).equals(current.get(OrderDdbSchema.FIELD_CONFIRM_CURRENCY))
          && Set.of("PAYMENT_CONFIRMING", "PAID")
              .contains(current.getOrDefault(OrderDdbSchema.FIELD_STATUS, OrderLineDdbRequestMapper.s("")).s())) return;
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void failed(String id, String key, Instant now, List<AtomicWrite> writes) {
    finish(id, false, key, now, false, writes);
  }

  public void expire(String id, Instant now, List<AtomicWrite> writes) {
    finish(id, false, null, now, false, writes);
  }

  public void paid(String id, String key, Instant now, List<AtomicWrite> writes) {
    finish(id, true, key, now, false, writes);
  }

  public Order cancel(String id, Instant now, List<AtomicWrite> writes) {
    finish(id, false, null, now, true, writes);
    return get(id).orElseThrow();
  }

  private void finish(
      String id, boolean paid, String key, Instant now,
      boolean manualCancel, List<AtomicWrite> writes) {
    Order order = get(id).orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    if (order.getLines().isEmpty()) throw OrderCustomException.invalidArgument("항목 기반 주문이 아닙니다.");
    if (paid && order.getStatus() == OrderStatus.PAID) {
      if (!OrderLineDdbRequestMapper.s(key).equals(read(id).get(OrderDdbSchema.FIELD_CONFIRM_KEY)))
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      return;
    }
    if (!paid && key == null && order.getStatus() == OrderStatus.PAYMENT_CONFIRMING)
      throw OrderCustomException.operationFailed("결제 승인 상태 확인이 필요합니다: " + id);
    if (!paid && key == null && order.getStatus() != OrderStatus.PAYMENT_PENDING) return;
    if (!paid && key != null && order.getStatus() == OrderStatus.CANCELLED) return;
    if (!paid && key == null && !manualCancel && now.isBefore(order.getExpiresAt()))
      throw OrderCustomException.operationFailed("주문 만료 시각 전입니다.");
    String status = paid ? "PAID" : "CANCELLED";
    var request = OrderLineDdbRequestMapper.finishOrder(
        order,
        id,
        paid,
        key,
        now,
        manualCancel,
        writes,
        status,
        this.orders,
        this.outbox,
        this.reservations,
        this.campaignTable,
        this.alternateReservations);
    try {
      ddb.transactWriteItems(request);
    } catch (TransactionCanceledException e) {
      Order current = get(id).orElseThrow();
      if (paid
          && current.getStatus() == OrderStatus.PAID
          && Objects.equals(key, current.getConfirmKey())) return;
      if (!paid && current.getStatus() == OrderStatus.CANCELLED) return;
      throw e;
    }
  }

  public void refunded(String id, String key, Instant now, List<AtomicWrite> writes) {
    Order order = get(id).orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    if (order.getStatus() == OrderStatus.REFUNDED && Objects.equals(key, order.getIdempotencyKey()))
      return;
    if (order.getLines().isEmpty()
        || order.getStatus() != OrderStatus.REFUNDING
        || !Objects.equals(key, order.getIdempotencyKey()))
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    var request = OrderLineDdbRequestMapper.refundOrder(
        order,
        id,
        key,
        now,
        writes,
        this.orders,
        this.outbox,
        this.reservations,
        this.campaignTable,
        this.alternateReservations);
    try {
      ddb.transactWriteItems(request);
    } catch (TransactionCanceledException exception) {
      Order current = get(id).orElseThrow();
      if (current.getStatus() == OrderStatus.REFUNDED
          && Objects.equals(key, current.getIdempotencyKey())) return;
      throw exception;
    }
  }

}
