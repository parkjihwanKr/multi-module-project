package com.memecommerce.order.contract.usecase.response;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder(toBuilder = true)
public class GetMyItemOrderResponse {
  @Builder.Default private final List<String> color = List.of();
  @Builder.Default private final List<String> size = List.of();
  @Builder.Default private final List<PrepareOrderLineResponse.Item> items = List.of();
  private final String id;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String itemOwnerNickname;
  private final String orderStatus;
  private final boolean refundReviewPending;
  private final Long returnShippingCost;
  private final Long approvedRefundAmount;
  private final String totalPrice;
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
        .totalPrice(totalPrice == null ? null : totalPrice.toPlainString())
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .itemOwnerNickname(itemOwnerNickname)
        .itemCoverImageKey(itemCoverImageKey)
        .build();
  }
}
