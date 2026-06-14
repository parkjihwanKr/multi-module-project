package com.memecommerce.payment.domain.factory;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentProviderStatus;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.PaymentTargetType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;

public class PaymentFactory {

  // PG confirm ?ㅽ뙣 寃곌낵瑜??대? Payment ?덉퐫?쒕줈 ?④만 ???ъ슜?쒕떎.
  public Payment of(
      String itemTargetId,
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

    return Payment.Builder.builder()
        .id(paymentId(PaymentTargetType.ORDER, orderId))
        .targetType(PaymentTargetType.ORDER)
        .targetId(orderId)
        .itemTargetId(itemTargetId)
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
      PaymentTargetType targetType,
      String targetId,
      String itemTargetId,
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

    return Payment.Builder.builder()
        .id(paymentId(targetType, targetId))
        .targetType(targetType)
        .targetId(targetId)
        .itemTargetId(itemTargetId)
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

  // PG confirm ?깃났 ??payment/outbox ?몃옖??뀡???ъ슜??Payment瑜??앹꽦?쒕떎.
  public Payment of(
      String orderId,
      String itemTargetId,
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
        .id(paymentId(PaymentTargetType.ORDER, orderId))
        .targetType(PaymentTargetType.ORDER)
        .targetId(orderId)
        .itemTargetId(itemTargetId)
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

  // paymentId??議곕┰?섎뒗 ?뺥깭??private
  private static String paymentId(PaymentTargetType targetType, String targetId) {
    DomainAssert.requireNonNull("targetType", targetType);
    DomainAssert.requireNonBlank("targetId", targetId);
    return targetType.getCode() + "#" + targetId;
  }
}
