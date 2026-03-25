package com.memecommerce.payment.domain.factory;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public class PaymentFactory {
  private final Clock clock;

  public PaymentFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  // providerStatus가 Failed 상태만 접근 가능
  public Payment of(
      String productId, String orderId, String idempotencyKey, Long productQty,
      String provider, BigDecimal price, String paymentKeyId, String providerStatus){
    // PG 사의 실패로 인한 Status 상태
    PaymentStatus status = PaymentStatus.FAILED;
    if (!providerStatus.equals("FAILED"))
      status = PaymentStatus.PG_FAILED;
    Instant now = Instant.now(clock);
    return Payment.Builder.builder()
        .id(orderId)
        .productId(productId)
        .status(PaymentStatus.PENDING)
        .paymentIntentId(idempotencyKey)
        .productQty(productQty)
        .provider(PaymentProvider.from(provider))
        .amount(price)
        .paymentKeyId(paymentKeyId)
        .status(status)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }


  public Payment of(
      String productId, String orderId, String rawReceiptUrl, String resultApprovedAt,
      String currency, String idempotencyKey, Long productQty, String provider){
    Instant approvedAt = null;
    if (resultApprovedAt != null && !resultApprovedAt.isBlank())
      approvedAt = OffsetDateTime.parse(resultApprovedAt).toInstant();

    Instant now = Instant.now(clock);
    return Payment.Builder.builder()
        .id(orderId)
        .productId(productId)
        .receiptUrl(rawReceiptUrl)
        .approvedAt(approvedAt)
        .currency(currency)
        .status(PaymentStatus.PENDING)
        .paymentIntentId(idempotencyKey)
        .productQty(productQty)
        .provider(PaymentProvider.from(provider))
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public Payment of(
      String orderId, String productId, String idempotencyKey, String provider,
      String paymentKey, String paymentMethod, String currency, Long amount,
      String resultApprovedAt, String rawReceiptUrl, Long productQty){
    Instant approvedAt = null;
    if (resultApprovedAt != null && !resultApprovedAt.isBlank())
      approvedAt = OffsetDateTime.parse(resultApprovedAt).toInstant();

    Instant now = Instant.now(clock);
    return Payment.Builder.builder()
        .id(orderId)
        .productId(productId)
        .receiptUrl(rawReceiptUrl)
        .approvedAt(approvedAt)
        .currency(currency)
        .paymentKeyId(paymentKey)
        .paymentMethod(paymentMethod)
        .amount(BigDecimal.valueOf(amount))
        .status(PaymentStatus.PENDING)
        .paymentIntentId(idempotencyKey)
        .productQty(productQty)
        .provider(PaymentProvider.from(provider))
        .createdAt(now)
        .updatedAt(now)
        .build();
  }
}
