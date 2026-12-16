package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.contract.support.OrderContractAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchOrderRequest {
  private final String id;
  private final String orderedSub;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String idempotencyKey;
  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;
  private final BigDecimal totalPrice;
  private final String currency;

  @Builder
  private PatchOrderRequest(
      String id,
      String orderedSub,
      String targetType,
      String targetId,
      Long quantity,
      String idempotencyKey,
      String paymentKey,
      String paymentProvider,
      String paymentMethod,
      BigDecimal totalPrice,
      String currency) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.targetType = OrderContractAssert.normalizeType("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.quantity = OrderContractAssert.requirePositiveQuantity("quantity", quantity);
    this.idempotencyKey =
        OrderContractAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.paymentProvider = ValidationAssert.trimToNull(paymentProvider);
    this.paymentMethod = ValidationAssert.trimToNull(paymentMethod);
    this.totalPrice = totalPrice;
    this.currency = ValidationAssert.trimToNull(currency);
  }

  public static PatchOrderRequest of(
      String id,
      String orderedSub,
      String targetType,
      String targetId,
      Long quantity,
      String idempotencyKey,
      String paymentKey,
      String paymentProvider,
      String paymentMethod,
      BigDecimal totalPrice,
      String currency) {
    return PatchOrderRequest.builder()
        .id(id)
        .orderedSub(orderedSub)
        .targetType(targetType)
        .targetId(targetId)
        .idempotencyKey(idempotencyKey)
        .paymentKey(paymentKey)
        .paymentMethod(paymentMethod)
        .paymentProvider(paymentProvider)
        .totalPrice(totalPrice)
        .currency(currency)
        .quantity(quantity)
        .build();
  }
}
