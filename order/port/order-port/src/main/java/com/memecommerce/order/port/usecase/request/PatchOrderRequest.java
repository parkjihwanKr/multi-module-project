package com.memecommerce.order.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/**
 * Prepare 과정으로 응답이 id, idempotencyKey를 내려주기에,
 * 이에 따라, CreateOrderCommand 또한, client에서 보내주는 값으로 id/idempotencyKey를 알고 있는게 맞음.
 * */
@Getter
public final class PatchOrderRequest {
  private final String id;
  private final String orderedSub;
  private final String productId;
  private final Long quantity;
  private final String idempotencyKey;
  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;
  private final BigDecimal totalPrice;
  private final String currency;

  @Builder
  private PatchOrderRequest(
      String id, String orderedSub, String productId, Long quantity,
      String idempotencyKey, String paymentKey, String paymentProvider,
      String paymentMethod, BigDecimal totalPrice, String currency){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.quantity = OrderAssert.requirePositiveQuantity("quantity", quantity);
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.paymentProvider = ValidationAssert.trimToNull(paymentProvider);
    this.paymentMethod = ValidationAssert.trimToNull(paymentMethod);
    this.totalPrice = totalPrice;
    this.currency = ValidationAssert.trimToNull(currency);
  }

  public static PatchOrderRequest of(
      String id, String orderedSub, String productId, Long quantity,
      String idempotencyKey, String paymentKey, String paymentProvider,
      String paymentMethod, BigDecimal totalPrice, String currency){
    return PatchOrderRequest.builder()
        .id(id)
        .orderedSub(orderedSub)
        .productId(productId)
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
