package com.memecommerce.payment.domain.factory;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;

public class PaymentFactory {

  // PG confirm 실패 결과를 내부 Payment 레코드로 남길 때 사용한다.
  public Payment of(
      String productId,
      String orderId,
      String idempotencyKey,
      Long productQty,
      String provider,
      BigDecimal price,
      String paymentKeyId,
      String providerStatus,
      Instant now) {
    PaymentStatus status = PaymentStatus.FAILED;
    if (!"FAILED".equals(providerStatus)) {
      status = PaymentStatus.PG_FAILED;
    }

    return Payment.Builder.builder()
        .id(orderId)
        .productId(productId)
        .status(status)
        .paymentIntentId(idempotencyKey)
        .productQty(productQty)
        .provider(PaymentProvider.from(provider))
        .amount(price)
        .paymentKeyId(paymentKeyId)
        .providerStatus(providerStatus)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  // PG confirm 성공 후 payment/outbox 트랜잭션에 사용할 Payment를 생성한다.
  public Payment of(
      String orderId,
      String productId,
      String idempotencyKey,
      String provider,
      String paymentKey,
      String paymentMethod,
      String currency,
      Long amount,
      String approvedAt,
      String rawReceiptUrl,
      Long productQty) {
    Instant parsedApprovedAt = null;
    if (approvedAt != null && !approvedAt.isBlank()) {
      parsedApprovedAt = OffsetDateTime.parse(approvedAt).toInstant();
    }

    Instant now = Instant.now();

    return Payment.Builder.builder()
        .id(orderId)
        .productId(productId)
        .status(PaymentStatus.PENDING)
        .paymentIntentId(idempotencyKey)
        .productQty(productQty)
        .provider(PaymentProvider.from(provider))
        .amount(amount == null ? null : BigDecimal.valueOf(amount))
        .currency(currency)
        .paymentKeyId(paymentKey)
        .paymentMethod(paymentMethod)
        .approvedAt(parsedApprovedAt)
        .receiptUrl(rawReceiptUrl)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }
}
