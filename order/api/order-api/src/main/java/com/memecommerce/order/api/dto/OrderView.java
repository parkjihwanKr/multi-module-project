package com.memecommerce.order.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderView {
  private String id;
  private String productId;
  private Number quantity;
  private String productOwnerNickname;
  private String orderedNickname;

  public static OrderView toView(
      String id, String productId, Long quantity,
      String productOwnerNickname, String orderedNickname){
    return OrderView.builder()
        .id(id)
        .productId(productId)
        .quantity(quantity)
        .productOwnerNickname(productOwnerNickname)
        .orderedNickname(orderedNickname)
        .build();
  }
}
