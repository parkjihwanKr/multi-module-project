package com.memecommerce.order.app.plan;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ConfirmOrderPaymentPlan {
  private static final String RESERVATION_STATUS_NONE = "NONE";

  private final String orderId;
  private final String idempotencyKey;
  private final String targetId;
  private final String targetType;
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
      String targetId,
      String targetType,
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
    this.targetId = targetId;
    this.targetType = targetType;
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

  public static ConfirmOrderPaymentPlan from(
      Order order, String orderStatus, InventoryReservationSnapshot inventoryReservationSnapshot,
      ConfirmProviderResult providerConfirmResult){
    return ConfirmOrderPaymentPlan.builder()
        .orderId(order.getId())
        .idempotencyKey(order.getIdempotencyKey())
        .targetId(order.getTargetId())
        .targetType(order.getOrderType().getCode())
        .price(order.getPrice())
        .productQty(order.getQuantity())
        .orderStatus(orderStatus)
        .reservationStatus(
            inventoryReservationSnapshot == null
                ? RESERVATION_STATUS_NONE
                : inventoryReservationSnapshot.getStatus())
        .provider(providerConfirmResult.getProvider())
        .providerPaymentKey(providerConfirmResult.getProviderPaymentKey())
        .providerStatus(providerConfirmResult.getProviderStatus())
        .amount(providerConfirmResult.getAmount())
        .currency(providerConfirmResult.getCurrency())
        .method(providerConfirmResult.getMethod())
        .approvedAt(providerConfirmResult.getApprovedAt())
        .rawReceipt(providerConfirmResult.getRawReceipt())
        .build();
  }
}
