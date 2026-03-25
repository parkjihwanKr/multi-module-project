package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.CheckoutOrderPlan;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;

public interface CheckoutOrderPolicyV1 {
  CheckoutOrderPlan plan(
      CheckoutOrderRequest request, ProductSnapshot productSnapshot,
      Optional<Order> existingOpt, UserSnapshot userSnapshot);
}
