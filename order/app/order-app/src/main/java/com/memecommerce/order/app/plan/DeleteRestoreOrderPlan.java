package com.memecommerce.order.app.plan;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** ?뚰봽????젣/蹂듦뎄 泥섎━???꾩슂??湲곕? ?곹깭瑜??대뒗?? */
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
