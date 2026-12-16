package com.memecommerce.order.contract.usecase.response;

import java.math.BigDecimal;
import java.time.Instant;
import com.memecommerce.common.contract.response.UseCaseSupport;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder(toBuilder = true)
public class GetOrderResponse {
  @Builder.Default private final List<String> color = List.of();
  @Builder.Default private final List<String> size = List.of();
  @Builder.Default private final List<PrepareOrderLineResponse.Item> items = List.of();
  private final String id;
  private final String targetType;
  private final String targetId;
  private final Long quantity;
  private final String orderStatus;
  private final boolean refundReviewPending;
  private final Long returnShippingCost;
  private final Long approvedRefundAmount;
  private final String idempotencyKey;
  private final String totalPrice;
  private final String createdAt;
  private final String paidAt;
  private final String cancelledAt;
  private final String cancelReason;
  private final String itemName;
  private final String itemDescription;
  private final String itemCoverImageKey;
  private final String itemOwnerNickname;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  public static GetOrderResponse of(
      String id,
      String targetType,
      String targetId,
      Long quantity,
      String orderStatus,
      String idempotencyKey,
      BigDecimal totalPrice,
      Instant createdAt,
      Instant paidAt,
      Instant cancelledAt,
      String cancelReason,
      String itemName,
      String itemDescription,
      String itemCoverImageKey,
      String itemOwnerNickname,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    return GetOrderResponse.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .quantity(quantity)
        .orderStatus(orderStatus)
        .idempotencyKey(idempotencyKey)
        .totalPrice(totalPrice == null ? null : totalPrice.toPlainString())
        .createdAt(UseCaseSupport.isoInstant(createdAt))
        .paidAt(UseCaseSupport.isoInstant(paidAt))
        .cancelledAt(UseCaseSupport.isoInstant(cancelledAt))
        .cancelReason(cancelReason)
        .itemName(itemName)
        .itemDescription(itemDescription)
        .itemCoverImageKey(itemCoverImageKey)
        .itemOwnerNickname(itemOwnerNickname)
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .build();
  }
}
