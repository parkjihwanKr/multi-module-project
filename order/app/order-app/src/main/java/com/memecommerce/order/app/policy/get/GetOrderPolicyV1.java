package com.memecommerce.order.app.policy.get;

import com.memecommerce.order.app.plan.GetOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;

/** 議고쉶 ?붿껌??????묎렐 媛???щ?瑜?寃利앺븳?? */
public interface GetOrderPolicyV1 {
  GetOrderPlan plan(GetOrderRequest request, Order order);
}
