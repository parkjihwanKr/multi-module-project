package com.memecommerce.order.port.snapshot;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.entity.Order;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderSnapshot {
  private final String id;
  private final String orderType;
  private final String idempotencyKey;
  private final BigDecimal price;
  private final String productId;
  private final Long productQty;
  private final String status;
  private final String orderedSub;

  @Builder
  private OrderSnapshot(
      String id, String orderType, String idempotencyKey, BigDecimal price,
      String productId, Long productQty, String status, String orderedSub) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.orderType = ValidationAssert.requireNonBlank("orderType", orderType);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.price = ValidationAssert.requirePositive("price", price);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.productQty = ValidationAssert.requirePositive("productQty", productQty);
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
  }

  public static OrderSnapshot of(
      String id, String idempotencyKey, BigDecimal price,
      String productId, Long productQty, String status, String orderedSub){
    return of(id, "PRODUCT", idempotencyKey, price, productId, productQty, status, orderedSub);
  }

  public static OrderSnapshot of(
      String id, String orderType, String idempotencyKey, BigDecimal price,
      String productId, Long productQty, String status, String orderedSub){
    return OrderSnapshot.builder()
        .id(id)
        .orderType(orderType)
        .idempotencyKey(idempotencyKey)
        .price(price)
        .productId(productId)
        .productQty(productQty)
        .status(status)
        .orderedSub(orderedSub)
        .build();
  }

  public static OrderSnapshot from(Order order){
    return OrderSnapshot.builder()
        .id(order.getId())
        .orderType(order.getOrderType().getCode())
        .idempotencyKey(order.getIdempotencyKey())
        .price(order.getPrice())
        .productId(order.getProductId())
        .productQty(order.getQuantity())
        .status(order.getStatus().getCode())
        .orderedSub(order.getOrderedSub())
        .build();
  }
}
