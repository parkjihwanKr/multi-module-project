package com.memecommerce.order.app.plan;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 단건 주문 조회 결과를 응답 정책과 함께 묶는다. */
public class GetOrderPlan {

  private final String id;
  private final String sub;
  public static GetOrderPlan of(String id, String sub){
    return GetOrderPlan.builder().id(id).sub(sub).build();
  }
}
