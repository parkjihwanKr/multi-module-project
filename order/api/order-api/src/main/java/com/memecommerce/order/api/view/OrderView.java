package com.memecommerce.order.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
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
  public static OrderView toView(
      String id, String productId, Long quantity,
      String productOwnerNickname, String orderedNickname,
      String idempotencyKey, String orderStatus){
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

  public static OrderView toIdempotencyKeyView(
      String id, String idempotencyKey, String orderStatus,
      Instant reservationExpiredAt, boolean overwriteExisting){
    return OrderView.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .orderStatus(orderStatus)
        .reservationExpiredAt(reservationExpiredAt)
        .overwriteExisting(overwriteExisting)
        .build();
  }
}
