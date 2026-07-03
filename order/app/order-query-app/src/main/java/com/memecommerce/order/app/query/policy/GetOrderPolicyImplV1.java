package com.memecommerce.order.app.query.policy;

import com.memecommerce.order.app.query.plan.GetOrderPlan;
import com.memecommerce.order.contract.usecase.request.GetOrderRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

/** 議고쉶 媛?ν븳 二쇰Ц?몄? ?앸퀎?먯? ?뚯쑀?먮? 湲곗??쇰줈 寃利앺븳?? */
public class GetOrderPolicyImplV1 implements GetOrderPolicyV1 {

  @Override
  public GetOrderPlan plan(GetOrderRequest request, Order order) {
    if (!request.getSub().equals(order.getOrderedSub()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    if (!order.getId().equals(request.getId()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);
    return GetOrderPlan.of(order.getId(), order.getOrderedSub());
  }
}
