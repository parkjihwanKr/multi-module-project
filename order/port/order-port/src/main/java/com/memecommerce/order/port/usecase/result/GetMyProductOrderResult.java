package com.memecommerce.order.port.usecase.result;

import com.memecommerce.order.domain.entity.Order;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetMyProductOrderResult {
  private final String id;
  private final String orderType;
  private final String productId;
  private final Long quantity;
  private final String productOwnerNickname;
  private final String orderStatus;
  private final BigDecimal totalPrice;
  private final String createdAt;
  private final String paidAt;
  private final String cancelledAt;
  private final String cancelReason;
  private final String paymentProvider;
  private final String paymentMethod;
  private final String productCoverImageKey;

  public static GetMyProductOrderResult toGetMyProductOrderResult(Order order) {
    return GetMyProductOrderResult.builder()
        .id(order.getId())
        .orderType(order.getOrderType().getCode())
        .productId(order.getProductId())
        .orderStatus(order.getStatus().getCode())
        .quantity(order.getQuantity())
        .createdAt(order.getCreatedAt() != null ? order.getCreatedAt().toString() : null)
        .cancelReason(
            order.getCancelReason() != null && order.getCancelReason().getCode() != null
                ? order.getCancelReason().getCode()
                : null)
        .cancelledAt(order.getCancelledAt() != null ? order.getCancelledAt().toString() : null)
        .paidAt(order.getPaidAt() != null ? order.getPaidAt().toString() : null)
        .totalPrice(order.getTotalPrice())
        .paymentProvider(order.getPaymentProvider())
        .paymentMethod(order.getPaymentMethod())
        .productOwnerNickname(order.getProductOwnerNickname())
        .productCoverImageKey(order.getProductCoverImageKey())
        .build();
  }
}
