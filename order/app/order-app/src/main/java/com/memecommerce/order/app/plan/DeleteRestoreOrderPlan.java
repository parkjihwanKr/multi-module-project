package com.memecommerce.order.app.plan;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeleteRestoreOrderPlan {
  private final String orderId;
  private final boolean flag;
  private final Long expectedVer;

  public static DeleteRestoreOrderPlan of(String orderId, boolean flag, Long expectedVer) {
    return DeleteRestoreOrderPlan.builder()
        .orderId(orderId)
        .flag(flag)
        .expectedVer(expectedVer)
        .build();
  }
}
