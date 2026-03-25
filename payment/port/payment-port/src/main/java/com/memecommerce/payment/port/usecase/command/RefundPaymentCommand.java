package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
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

  public RefundPaymentCommand(
      String orderId, String productId,
      String paymentKeyId, String cancelReason,
      Long cancelAmount, Long taxFreeAmount, String idempotencyKey) {
    DomainAssert.requireNonNull("orderId", orderId);
    DomainAssert.requireNonNull("productId", productId);
    DomainAssert.requireNonNull("paymentKeyId", paymentKeyId);
    DomainAssert.requireNonNull("cancelReason", cancelReason);

    // if (cancelAmount != null) DomainAssert.requireTrue(cancelAmount > 0, "cancelAmount must be > 0");
    // if (taxFreeAmount != null) DomainAssert.requireTrue(taxFreeAmount >= 0, "taxFreeAmount must be >= 0");
    // if (cancelAmount != null && taxFreeAmount != null)
    //  DomainAssert.requireTrue(taxFreeAmount <= cancelAmount, "taxFreeAmount must be <= cancelAmount");

    if (idempotencyKey != null) DomainAssert.requireNonNull("idempotencyKey", idempotencyKey);

    this.orderId = orderId;
    this.productId = productId;
    this.paymentKeyId = paymentKeyId;
    this.cancelReason = cancelReason;
    this.cancelAmount = cancelAmount;
    this.taxFreeAmount = taxFreeAmount;
    this.idempotencyKey = idempotencyKey;
  }

  public static RefundPaymentCommand of(
      String orderId,
      String productId,
      String paymentKeyId,
      String cancelReason,
      Long cancelAmount,
      Long taxFreeAmount,
      String idempotencyKey
  ) {
    return RefundPaymentCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .paymentKeyId(paymentKeyId)
        .cancelReason(cancelReason)
        .cancelAmount(cancelAmount)
        .taxFreeAmount(taxFreeAmount)
        .idempotencyKey(idempotencyKey)
        .build();
  }

  public static RefundPaymentCommand from(
      RefundPaymentSnapshot refundPaymentSnapshot, String cancelReason) {
    DomainAssert.requireNonNull("refundPaymentSnapshot", refundPaymentSnapshot);
    DomainAssert.requireNonNull("orderId", refundPaymentSnapshot.getOrderId());
    DomainAssert.requireNonNull("paymentKey", refundPaymentSnapshot.getPaymentKey());

    return RefundPaymentCommand.builder()
        .orderId(refundPaymentSnapshot.getOrderId())
        .productId(refundPaymentSnapshot.getProductId())
        .paymentKeyId(refundPaymentSnapshot.getPaymentKey())
        .cancelReason(cancelReason)
        .cancelAmount(refundPaymentSnapshot.getAmount())
        // .taxFreeAmount(refundPaymentSnapshot.getTaxFreeAmount())
        .idempotencyKey(refundPaymentSnapshot.getIdempotencyKey())
        .build();
  }
}
