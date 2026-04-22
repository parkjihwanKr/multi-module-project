package com.memecommerce.order.app.plan;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetOrderPlan {

  private final String id;
  private final String sub;
  public static GetOrderPlan of(String id, String sub){
    return GetOrderPlan.builder().id(id).sub(sub).build();
  }
}
