package com.memecommerce.order.app.plan;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentPlan {
  private final String orderId;
  private final String idempotencyKey;
  private final String productId;
  private final BigDecimal price;
  private final Long productQty;
  private final String orderStatus;
  private final String reservationStatus;
  private final String provider;
  private final String providerPaymentKey;
  private final String providerStatus;
  private final Long amount;
  private final String currency;
  private final String method;
  private final String approvedAt;
  private final String rawReceipt;

  @Builder
  private ConfirmOrderPaymentPlan(
      String orderId,
      String idempotencyKey,
      String productId,
      BigDecimal price,
      Long productQty,
      String orderStatus,
      String reservationStatus,
      String provider,
      String providerPaymentKey,
      String providerStatus,
      Long amount,
      String currency,
      String method,
      String approvedAt,
      String rawReceipt) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.price = price;
    this.productQty = productQty;
    this.orderStatus = orderStatus;
    this.reservationStatus = reservationStatus;
    this.provider = provider;
    this.providerPaymentKey = providerPaymentKey;
    this.providerStatus = providerStatus;
    this.amount = amount;
    this.currency = currency;
    this.method = method;
    this.approvedAt = approvedAt;
    this.rawReceipt = rawReceipt;
  }
}
