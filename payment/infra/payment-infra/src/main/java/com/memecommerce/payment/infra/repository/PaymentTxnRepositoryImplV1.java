package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV1;
import com.memecommerce.payment.port.usecase.command.ConfirmTxnCommand;
import com.memecommerce.payment.port.usecase.result.ConfirmTxnResult;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

@RequiredArgsConstructor
public class PaymentTxnRepositoryImplV1 implements PaymentTxnRepositoryV1 {

  private final DynamoDbClient ddb;

  private final String inventoryReservationTable;
  private final String paymentTable;
  private final String orderTable;
  private final String outboxTable;

  @Override
  public ConfirmTxnResult applyConfirmedPayment(ConfirmTxnCommand command) {
    // 0) 최소 검증
    Payment payment = command.getPayment();
    String orderId = command.getOrderId();

    if (payment == null)
      throw new IllegalArgumentException("payment is required");

    // 1) TransactWrite 구성
    //   - Reservation consume/update
    //   - Put Payment (멱등)
    //   - Update Order status (PREPARE -> PAID/CONFIRM 등)
    //   - Put Outbox (후속 비동기 트리거)
    final String toReservationStatus = "CONSUMED";
    Instant now = Instant.now();

    TransactWriteItem updateInventoryReservation = TransactWriteItem.builder()
        .update(Update.builder()
            .tableName(inventoryReservationTable)
            .key(toOrderKey(command.getOrderId())) // reservation pk : orderId
            .updateExpression("SET #status = :to, #updatedAt = :now")
            .conditionExpression("#status = :from AND #expiresAt > :now")
            .expressionAttributeNames(Map.of(
                "#status", "status",
                "#updatedAt", "updatedAt",
                "#expiresAt", "expiresAt"
            ))
            .expressionAttributeValues(Map.of(
                ":from", s("HELD"),
                ":to", s(toReservationStatus),
                ":now", n(now.toEpochMilli())
            ))
            .build())
        .build();

    TransactWriteItem putPayment = TransactWriteItem.builder()
        .put(Put.builder()
            .tableName(paymentTable)
            .item(toPaymentItem(payment))
            .conditionExpression("attribute_not_exists(#id) OR #paymentKeyId = :pk")
            .expressionAttributeNames(Map.of(
                "#id", "id",
                "#paymentKeyId", "paymentKeyId"
            ))
            .expressionAttributeValues(Map.of(
                ":pk", s(payment.getPaymentKeyId())
            ))
            .build())
        .build();

    // Order 상태전이: PREPARE만 PAID/CONFIRM로 전이 허용
    final String toOrderStatus = "PAID";
    TransactWriteItem updateOrderStatus = TransactWriteItem.builder()
        .update(Update.builder()
            .tableName(orderTable)
            .key(toOrderKey(orderId))
            .updateExpression("SET #status = :to, #updatedAt = :now")
            .conditionExpression("#status = :from")
            .expressionAttributeNames(Map.of(
                "#status", "status",
                "#updatedAt", "updatedAt"
            ))
            .expressionAttributeValues(Map.of(
                ":from", s("PREPARE"),
                ":to", s("PAID"),       // 또는 CONFIRM 등 네 상태모델에 맞게
                ":now", n(Instant.now().toEpochMilli())
            ))
            .build())
        .build();

    // Outbox: 결제완료 이벤트 기록 (processor가 SQS publish)
    String outboxId = paymentConfirmedOutboxId(orderId, payment.getId());

    TransactWriteItem putOutbox = TransactWriteItem.builder()
        .put(Put.builder()
            .tableName(outboxTable)
            .item(toOutboxItem(outboxId, payment, orderId))
            .conditionExpression("attribute_not_exists(#id)")
            .expressionAttributeNames(Map.of("#id", "id"))
            .build())
        .build();

    // InventoryReservation, Payment, Order, Outbox를 한 트랜잭션으로 묶어서 처리
    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
        .transactItems(
            updateInventoryReservation, putPayment,
            updateOrderStatus, putOutbox)
        .build();

    ddb.transactWriteItems(req);

    return ConfirmTxnResult.of(
        orderId, payment.getId(), outboxId,
        command.getIdempotencyKey(), toOrderStatus, toReservationStatus);
  }

  // DynamoDB Item Builders
  private Map<String, AttributeValue> toPaymentItem(Payment p) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(p.getId()));
    m.put("orderId", s(p.getOrderId()));
    m.put("productId", s(p.getProductId()));
    m.put("productQuantity", n(p.getProductQuantity()));

    // 원 단위 amount(정수)로 저장하는 걸 강력 추천
    if (p.getAmount() != null)
      m.put("amount", n(p.getAmount().longValueExact()));

    if (p.getCurrency() != null) m.put("currency", s(p.getCurrency()));
    if (p.getProvider() != null) m.put("provider", s(p.getProvider().name()));
    if (p.getPaymentKeyId() != null) m.put("paymentKeyId", s(p.getPaymentKeyId()));
    if (p.getProviderStatus() != null) m.put("providerStatus", s(p.getProviderStatus()));
    if (p.getReceiptUrl() != null) m.put("receiptUrl", s(p.getReceiptUrl()));
    if (p.getPaymentIntentId() != null) m.put("paymentIntentId", s(p.getPaymentIntentId()));

    if (p.getStatus() != null) m.put("status", s(p.getStatus().name()));

    if (p.getCreatedAt() != null) m.put("createdAt", n(p.getCreatedAt().toEpochMilli()));
    if (p.getUpdatedAt() != null) m.put("updatedAt", n(p.getUpdatedAt().toEpochMilli()));
    if (p.getApprovedAt() != null) m.put("approvedAt", n(p.getApprovedAt().toEpochMilli()));

    // refund 관련은 필요시 추가 저장
    if (p.getRefundStatus() != null) m.put("refundStatus", s(p.getRefundStatus().name()));
    if (p.getRefundReason() != null) m.put("refundReason", s(p.getRefundReason()));
    if (p.getRefundRequestedAt() != null) m.put("refundRequestedAt", n(p.getRefundRequestedAt().toEpochMilli()));
    if (p.getRefundProcessedAt() != null) m.put("refundProcessedAt", n(p.getRefundProcessedAt().toEpochMilli()));
    if (p.getRefundCompletedAt() != null) m.put("refundCompletedAt", n(p.getRefundCompletedAt().toEpochMilli()));

    return m;
  }

  private Map<String, AttributeValue> toOrderKey(String orderId) {
    // 예: PK = id, SK 없음
    return Map.of("id", s(orderId));
  }

  private Map<String, AttributeValue> toOutboxItem(String outboxId, Payment p, String orderId) {
    long now = Instant.now().toEpochMilli();

    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(outboxId));
    m.put("eventType", s("PAYMENT_CONFIRMED"));
    m.put("status", s("PENDING"));
    m.put("orderId", s(orderId));
    m.put("paymentId", s(p.getId()));
    m.put("createdAt", n(now));
    m.put("updatedAt", n(now));
    return m;
  }



  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }

  private static AttributeValue n(Long v) {
    return AttributeValue.builder().n(String.valueOf(v)).build();
  }

  private static String paymentConfirmedOutboxId(String orderId, String paymentId) {
    return "PAYMENT_CONFIRMED#" + orderId + "#" + paymentId;
  }
}
