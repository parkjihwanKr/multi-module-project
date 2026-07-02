package com.memecommerce.payment.domain.factory;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentProviderStatus;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;

public class PaymentFactory {

  public Payment of(
      String targetItemId,
      String orderId,
      String idempotencyKey,
      Long productQty,
      String provider,
      BigDecimal price,
      String paymentKeyId,
      String providerStatus,
      Instant now) {
    PaymentProviderStatus normalizedProviderStatus = PaymentProviderStatus.from(providerStatus);
    PaymentStatus status = PaymentStatus.FAILED;
    if (normalizedProviderStatus != PaymentProviderStatus.FAILED) {
      status = PaymentStatus.PG_FAILED;
    }

    return Payment.builder()
        .id(paymentId(orderId))
        .itemTargetType(PaymentItemTargetType.PRODUCT)
        .targetId(orderId)
        .targetItemId(targetItemId)
        .status(status)
        .paymentIntentId(idempotencyKey)
        .productQty(productQty)
        .provider(PaymentProvider.from(provider))
        .amount(price)
        .paymentKeyId(paymentKeyId)
        .providerStatus(normalizedProviderStatus)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public Payment target(
      PaymentItemTargetType itemTargetType,
      String targetId,
      String targetItemId,
      String sub,
      String idempotencyKey,
      Long productQty,
      String provider,
      BigDecimal amount,
      String currency,
      String paymentKeyId,
      String providerStatus,
      String paymentMethod,
      String approvedAt,
      String rawReceiptUrl,
      Instant now) {
    Instant parsedApprovedAt = null;
    if (approvedAt != null && !approvedAt.isBlank()) {
      parsedApprovedAt = OffsetDateTime.parse(approvedAt).toInstant();
    }

    PaymentProviderStatus normalizedProviderStatus = PaymentProviderStatus.from(providerStatus);
    PaymentStatus status =
        normalizedProviderStatus.isDone() ? PaymentStatus.SUCCEEDED : PaymentStatus.PG_FAILED;

    return Payment.builder()
        .id(paymentId(targetId))
        .itemTargetType(itemTargetType)
        .targetId(targetId)
        .targetItemId(targetItemId)
        .sub(sub)
        .status(status)
        .paymentIntentId(idempotencyKey)
        .productQty(productQty)
        .provider(PaymentProvider.from(provider))
        .amount(amount)
        .currency(currency)
        .paymentKeyId(paymentKeyId)
        .paymentMethod(paymentMethod)
        .approvedAt(parsedApprovedAt)
        .receiptUrl(rawReceiptUrl)
        .providerStatus(normalizedProviderStatus)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public Payment of(
      String orderId,
      String targetItemId,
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

    return Payment.builder()
        .id(paymentId(orderId))
        .itemTargetType(PaymentItemTargetType.PRODUCT)
        .targetId(orderId)
        .targetItemId(targetItemId)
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

  private static String paymentId(String orderId) {
    DomainAssert.requireNonBlank("orderId", orderId);
    return "ORDER#" + orderId;
  }
}
