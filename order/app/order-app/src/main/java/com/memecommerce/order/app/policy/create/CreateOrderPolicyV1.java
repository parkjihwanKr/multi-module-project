package com.memecommerce.order.app.policy.create;

import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.util.Optional;

/** 생성 요청을 도메인 처리 계획으로 변환한다. */
public interface CreateOrderPolicyV1 {
  CreateOrderPlan plan(
      CreateOrderCommand cmd, ProductSnapshot snapshot, Optional<Order> existingOrderOpt);
}
