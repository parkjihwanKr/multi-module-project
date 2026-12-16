package com.memecommerce.order.contract.usecase.response;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder(toBuilder = true)
public class GetMyOrderResponse {
  @Builder.Default private final List<String> color = List.of();
  @Builder.Default private final List<String> size = List.of();
  @Builder.Default private final List<PrepareOrderLineResponse.Item> items = List.of();
  private final String id;
  private final String targetType;
  private final String targetId;
  private final String itemName;
  private final Long quantity;
  private final Long price;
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

  public static GetMyOrderResponse of(
      String id,
      String targetType,
      String targetId,
      String itemName,
      String orderStatus,
      Long quantity,
      Long price,
      String createdAt,
      String cancelReason,
      String cancelledAt,
      String paidAt,
      BigDecimal totalPrice,
      String paymentProvider,
      String paymentMethod,
      String itemOwnerNickname,
      String itemCoverImageKey) {
    return GetMyOrderResponse.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .itemName(itemName)
        .orderStatus(orderStatus)
        .quantity(quantity)
        .price(price)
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
