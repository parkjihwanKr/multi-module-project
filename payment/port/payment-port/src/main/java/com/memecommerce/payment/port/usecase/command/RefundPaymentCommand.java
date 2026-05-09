package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundPaymentCommand {

  private final String orderId;
  private final String productId;
  private final String paymentKeyId;

  private final String cancelReason;
  private final Long cancelAmount;
  private final Long taxFreeAmount;
  private final String idempotencyKey;
  private final String provider;
  private final Long expectedVer;

  public RefundPaymentCommand(
      String orderId,
      String productId,
      String paymentKeyId,
      String cancelReason,
      Long cancelAmount,
      Long taxFreeAmount,
      String idempotencyKey,
      String provider,
      Long expectedVer) {

    validateAll(
        orderId,
        productId,
        paymentKeyId,
        cancelReason,
        cancelAmount,
        taxFreeAmount,
        idempotencyKey,
        provider,
        expectedVer);

    this.orderId = orderId;
    this.productId = productId;
    this.paymentKeyId = paymentKeyId;
    this.cancelReason = cancelReason;
    this.cancelAmount = cancelAmount;
    this.taxFreeAmount = taxFreeAmount;
    this.idempotencyKey = idempotencyKey;
    this.provider = provider;
    this.expectedVer = expectedVer;
  }

  private static void validateAll(
      String orderId,
      String productId,
      String paymentKeyId,
      String cancelReason,
      Long cancelAmount,
      Long taxFreeAmount,
      String idempotencyKey,
      String provider,
      Long expectedVer) {

    // 1) 怨듯넻 ?앸퀎??寃利?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("productId", productId));

    // 2) Payment ?꾨뱶 寃利?
    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("paymentKeyId", paymentKeyId),
            () -> ValidationAssert.requireNonBlank("cancelReason", cancelReason),
            () -> PaymentAssert.requirePositiveAmount("cancelAmount", cancelAmount),
            () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requirePositive("expectedVer", expectedVer));

    // 3) ?좏깮 ?꾨뱶 寃利?
    if (taxFreeAmount != null) {
      paymentErrors.merge(
          ValidationAssert.collect(
              () -> PaymentAssert.requireNonNegativeAmount("taxFreeAmount", taxFreeAmount)));
    }

    if (idempotencyKey != null) {
      paymentErrors.merge(
          ValidationAssert.collect(
              () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey)));
    }

    // 4) ?먮윭 蹂묓빀
    errors.merge(paymentErrors);

    // 5) 寃곗젣 ?덉쇅濡?蹂??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static RefundPaymentCommand of(
      String orderId,
      String productId,
      String paymentKeyId,
      String cancelReason,
      Long cancelAmount,
      Long taxFreeAmount,
      String idempotencyKey,
      String provider,
      Long expectedVer) {

    return RefundPaymentCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .paymentKeyId(paymentKeyId)
        .cancelReason(cancelReason)
        .cancelAmount(cancelAmount)
        .taxFreeAmount(taxFreeAmount)
        .idempotencyKey(idempotencyKey)
        .provider(provider)
        .expectedVer(expectedVer)
        .build();
  }

  public static RefundPaymentCommand from(
      RefundPaymentSnapshot refundPaymentSnapshot,
      String cancelReason) {

    ValidationAssert.requireNonNull("refundPaymentSnapshot", refundPaymentSnapshot);

    return RefundPaymentCommand.builder()
        .orderId(refundPaymentSnapshot.getOrderId())
        .productId(refundPaymentSnapshot.getProductId())
        .paymentKeyId(refundPaymentSnapshot.getPaymentKey())
        .cancelReason(cancelReason)
        .cancelAmount(refundPaymentSnapshot.getAmount())
        .idempotencyKey(refundPaymentSnapshot.getIdempotencyKey())
        .provider(refundPaymentSnapshot.getProvider())
        .expectedVer(refundPaymentSnapshot.getVer())
        .build();
  }
}