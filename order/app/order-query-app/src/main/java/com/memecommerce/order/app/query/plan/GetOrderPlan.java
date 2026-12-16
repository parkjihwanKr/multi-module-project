package com.memecommerce.order.app.query.plan;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** ?④굔 二쇰Ц 議고쉶 寃곌낵瑜??묐떟 ?뺤콉怨??④퍡 臾띕뒗?? */
public class GetOrderPlan {

  private final String id;
  private final String sub;

  public static GetOrderPlan of(String id, String sub) {
    return GetOrderPlan.builder().id(id).sub(sub).build();
  }
}
