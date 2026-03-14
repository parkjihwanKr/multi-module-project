package com.memecommerce.order.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memecommerce.order.port.usecase.general.response.CheckoutOrderResponse;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrderView {

  private String id;
  private String productId;
  private Number quantity;
  private String productOwnerNickname;
  private String orderedNickname;
  private Boolean overwriteExisting;
  private String orderStatus;
  private String idempotencyKey;
  private Instant reservationExpiredAt;

  private Number totalPrice;
  private Instant createdAt;
  private Instant paidAt;
  private Instant cancelledAt;
  private String cancelReason;
  private String paymentProvider;
  private String paymentMethod;

  private String productName;
  private String productDescription;
  private String productCoverImageKey;

  @Deprecated(since = "2026-01-29", forRemoval = true)
  public static OrderView toView(
      String id, String productId, Long quantity,
      String productOwnerNickname, String orderedNickname,
      String idempotencyKey, String orderStatus) {

    return OrderView.builder()
        .id(id)
        .productId(productId)
        .idempotencyKey(idempotencyKey)
        .orderStatus(orderStatus)
        .quantity(quantity)
        .productOwnerNickname(productOwnerNickname)
        .orderedNickname(orderedNickname)
        .build();
  }

  public static OrderView toCheckoutView(CheckoutOrderResponse response){
    return OrderView.builder().build();
  }

  public static OrderView toCancelView(
      String id, String productId, Long quantity, String orderStatus) {

    return OrderView.builder()
        .id(id)
        .productId(productId)
        .orderStatus(orderStatus)
        .quantity(quantity)
        .build();
  }

  public static OrderView toIdempotencyKeyView(
      String id, String idempotencyKey,
      String reservationExpiredAt, boolean overwriteExisting) {

    return OrderView.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .reservationExpiredAt(null)
        .overwriteExisting(overwriteExisting)
        .build();
  }

  public static OrderView toRefundView(RefundOrderResponse result){
    return OrderView.builder().build();
  }
}
