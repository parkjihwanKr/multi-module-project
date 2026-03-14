package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV1;
import com.memecommerce.payment.port.usecase.result.ConfirmTxnResult;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentTxnRepositoryImplV1 implements PaymentTxnRepositoryV1 {

  private final DynamoDbClient ddb;
  private final String paymentTable;
  private final String outboxTable;

  public PaymentTxnRepositoryImplV1(
      DynamoDbClient ddb, String paymentTable, String outboxTable){
    this.ddb = ddb;
    this.paymentTable = paymentTable;
    this.outboxTable = outboxTable;
  }

  @Override
  public ConfirmTxnResult applyConfirmedPayment() {
    return ConfirmTxnResult.of(
        null, null, null,
        null, null, null);
  }

//  // DynamoDB Item Builders
//  private Map<String, AttributeValue> toPaymentItem(Payment p) {
//    Map<String, AttributeValue> m = new HashMap<>();
//    m.put("id", s(p.getId()));
//    m.put("orderId", s(p.getOrderId()));
//    m.put("productId", s(p.getProductId()));
//    m.put("productQuantity", n(p.getProductQuantity()));
//
//    // 원 단위 amount(정수)로 저장하는 걸 강력 추천
//    if (p.getAmount() != null)
//      m.put("amount", n(p.getAmount().longValueExact()));
//
//    if (p.getCurrency() != null) m.put("currency", s(p.getCurrency()));
//    if (p.getProvider() != null) m.put("provider", s(p.getProvider().name()));
//    if (p.getPaymentKeyId() != null) m.put("paymentKeyId", s(p.getPaymentKeyId()));
//    if (p.getProviderStatus() != null) m.put("providerStatus", s(p.getProviderStatus()));
//    if (p.getReceiptUrl() != null) m.put("receiptUrl", s(p.getReceiptUrl()));
//    if (p.getPaymentIntentId() != null) m.put("paymentIntentId", s(p.getPaymentIntentId()));
//
//    if (p.getStatus() != null) m.put("status", s(p.getStatus().name()));
//
//    if (p.getCreatedAt() != null) m.put("createdAt", n(p.getCreatedAt().toEpochMilli()));
//    if (p.getUpdatedAt() != null) m.put("updatedAt", n(p.getUpdatedAt().toEpochMilli()));
//    if (p.getApprovedAt() != null) m.put("approvedAt", n(p.getApprovedAt().toEpochMilli()));
//
//    // refund 관련은 필요시 추가 저장
//    if (p.getRefundStatus() != null) m.put("refundStatus", s(p.getRefundStatus().name()));
//    if (p.getRefundReason() != null) m.put("refundReason", s(p.getRefundReason()));
//    if (p.getRefundRequestedAt() != null) m.put("refundRequestedAt", n(p.getRefundRequestedAt().toEpochMilli()));
//    if (p.getRefundProcessedAt() != null) m.put("refundProcessedAt", n(p.getRefundProcessedAt().toEpochMilli()));
//    if (p.getRefundCompletedAt() != null) m.put("refundCompletedAt", n(p.getRefundCompletedAt().toEpochMilli()));
//
//    return m;
//  }
//
//  private Map<String, AttributeValue> toOrderKey(String orderId) {
//    // 예: PK = id, SK 없음
//    return Map.of("id", s(orderId));
//  }
//
//  private Map<String, AttributeValue> toOutboxItem(String outboxId, Payment p, String orderId) {
//    long now = Instant.now().toEpochMilli();
//
//    Map<String, AttributeValue> m = new HashMap<>();
//    m.put("id", s(outboxId));
//    m.put("eventType", s("PAYMENT_CONFIRMED"));
//    m.put("status", s("PENDING"));
//    m.put("orderId", s(orderId));
//    m.put("paymentId", s(p.getId()));
//    m.put("createdAt", n(now));
//    m.put("updatedAt", n(now));
//    return m;
//  }
//
//
//
//  private static AttributeValue s(String v) {
//    return AttributeValue.builder().s(v).build();
//  }
//
//  private static AttributeValue n(Long v) {
//    return AttributeValue.builder().n(String.valueOf(v)).build();
//  }
//
//  private static String paymentConfirmedOutboxId(String orderId, String paymentId) {
//    return "PAYMENT_CONFIRMED#" + orderId + "#" + paymentId;
//  }
}
