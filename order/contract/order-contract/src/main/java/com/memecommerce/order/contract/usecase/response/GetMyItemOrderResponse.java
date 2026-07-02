package com.memecommerce.order.contract.usecase.response;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetMyItemOrderResponse {
  private final String id;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String itemOwnerNickname;
  private final String orderStatus;
  private final BigDecimal totalPrice;
  private final String createdAt;
  private final String paidAt;
  private final String cancelledAt;
  private final String cancelReason;
  private final String paymentProvider;
  private final String paymentMethod;
  private final String itemCoverImageKey;

  public static GetMyItemOrderResponse of(
      String id,
      String targetType,
      String targetId,
      String orderStatus,
      Long quantity,
      String createdAt,
      String cancelReason,
      String cancelledAt,
      String paidAt,
      BigDecimal totalPrice,
      String paymentProvider,
      String paymentMethod,
      String itemOwnerNickname,
      String itemCoverImageKey) {
    return GetMyItemOrderResponse.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .orderStatus(orderStatus)
        .quantity(quantity)
        .createdAt(createdAt)
        .cancelReason(cancelReason)
        .cancelledAt(cancelledAt)
        .paidAt(paidAt)
        .totalPrice(totalPrice)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .itemOwnerNickname(itemOwnerNickname)
        .itemCoverImageKey(itemCoverImageKey)
        .build();
  }
}
