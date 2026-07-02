package com.memecommerce.order.app.policy.refund;

import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.domain.entity.Order;

public interface RefundOrderPolicyV1 {
  void plan(RefundOrderRequest cmd, Order order);
}
